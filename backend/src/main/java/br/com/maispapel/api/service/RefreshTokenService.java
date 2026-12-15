package br.com.maispapel.api.service;

import br.com.maispapel.api.domain.RefreshToken;
import br.com.maispapel.api.domain.User;
import br.com.maispapel.api.exception.InvalidRefreshTokenException;
import br.com.maispapel.api.repository.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Emite, rotaciona e revoga refresh tokens opacos.
 * O valor bruto nunca é persistido: apenas o hash SHA-256.
 * Reuso de um token já rotacionado revoga todas as sessões ativas do usuário.
 */
@Service
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final Duration refreshExpiration;
    private final SecureRandom secureRandom = new SecureRandom();

    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository,
                               @Value("${app.auth.refresh-expiration-days:7}") long expirationDays) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.refreshExpiration = Duration.ofDays(expirationDays);
    }

    @Transactional
    public IssuedRefreshToken issue(User user) {
        return createToken(user);
    }

    private IssuedRefreshToken createToken(User user) {
        String rawToken = generateRawToken();

        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setTokenHash(hash(rawToken));
        token.setExpiresAt(Instant.now().plus(refreshExpiration));
        refreshTokenRepository.save(token);

        return new IssuedRefreshToken(rawToken, token.getExpiresAt(), user);
    }

    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public IssuedRefreshToken rotate(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new InvalidRefreshTokenException("Refresh token ausente");
        }

        RefreshToken token = refreshTokenRepository.findByTokenHash(hash(rawToken))
                .orElseThrow(() -> new InvalidRefreshTokenException("Refresh token inválido"));

        Instant now = Instant.now();

        if (token.getRevokedAt() != null) {
            // Reuso detectado: revoga todas as sessões ativas do usuário.
            refreshTokenRepository.revokeAllActiveByUserId(token.getUser().getId(), now);
            throw new InvalidRefreshTokenException("Refresh token reutilizado; sessões revogadas");
        }

        if (token.getExpiresAt().isBefore(now)) {
            token.setRevokedAt(now);
            refreshTokenRepository.save(token);
            throw new InvalidRefreshTokenException("Refresh token expirado");
        }

        token.setRevokedAt(now);
        refreshTokenRepository.save(token);
        return createToken(token.getUser());
    }

    @Transactional
    public void revoke(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        refreshTokenRepository.findByTokenHash(hash(rawToken))
                .ifPresent(token -> {
                    if (token.getRevokedAt() == null) {
                        token.setRevokedAt(Instant.now());
                        refreshTokenRepository.save(token);
                    }
                });
    }

    @Transactional
    public void revokeAllForUser(UUID userId) {
        refreshTokenRepository.revokeAllActiveByUserId(userId, Instant.now());
    }

    private String generateRawToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String hash(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 indisponível", ex);
        }
    }

    public record IssuedRefreshToken(String token, Instant expiresAt, User user) {}
}
