package br.com.maispapel.api.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Cria e limpa o cookie httpOnly do refresh token.
 * Em produção use COOKIE_SECURE=true e COOKIE_SAME_SITE=None (frontend/API em sites diferentes).
 */
@Component
public class RefreshCookieService {

    public static final String COOKIE_NAME = "refresh_token";
    private static final String COOKIE_PATH = "/api/v1/auth";

    private final boolean secure;
    private final String sameSite;
    private final Duration maxAge;

    public RefreshCookieService(@Value("${app.auth.cookie-secure:false}") boolean secure,
                                @Value("${app.auth.cookie-same-site:Lax}") String sameSite,
                                @Value("${app.auth.refresh-expiration-days:7}") long expirationDays) {
        this.secure = secure;
        this.sameSite = sameSite;
        this.maxAge = Duration.ofDays(expirationDays);
    }

    public ResponseCookie create(String rawToken) {
        return ResponseCookie.from(COOKIE_NAME, rawToken)
                .httpOnly(true)
                .secure(secure)
                .sameSite(sameSite)
                .path(COOKIE_PATH)
                .maxAge(maxAge)
                .build();
    }

    public ResponseCookie clear() {
        return ResponseCookie.from(COOKIE_NAME, "")
                .httpOnly(true)
                .secure(secure)
                .sameSite(sameSite)
                .path(COOKIE_PATH)
                .maxAge(Duration.ZERO)
                .build();
    }
}
