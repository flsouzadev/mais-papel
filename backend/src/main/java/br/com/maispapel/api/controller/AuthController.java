package br.com.maispapel.api.controller;

import br.com.maispapel.api.config.RefreshCookieService;
import br.com.maispapel.api.domain.User;
import br.com.maispapel.api.domain.enums.Role;
import br.com.maispapel.api.dto.auth.AuthResponseDTO;
import br.com.maispapel.api.dto.auth.LoginRequestDTO;
import br.com.maispapel.api.dto.auth.MeResponseDTO;
import br.com.maispapel.api.dto.auth.RegisterRequestDTO;
import br.com.maispapel.api.exception.ConflictException;
import br.com.maispapel.api.exception.InvalidRefreshTokenException;
import br.com.maispapel.api.exception.ResourceNotFoundException;
import br.com.maispapel.api.repository.UserRepository;
import br.com.maispapel.api.service.JwtService;
import br.com.maispapel.api.service.RefreshTokenService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Autenticação", description = "Cadastro, login, refresh, logout e usuário atual")
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final RefreshTokenService refreshTokenService;
    private final RefreshCookieService refreshCookieService;

    public AuthController(UserRepository userRepository,
                          PasswordEncoder passwordEncoder,
                          JwtService jwtService,
                          AuthenticationManager authenticationManager,
                          RefreshTokenService refreshTokenService,
                          RefreshCookieService refreshCookieService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
        this.refreshTokenService = refreshTokenService;
        this.refreshCookieService = refreshCookieService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponseDTO> register(@RequestBody @Valid RegisterRequestDTO request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new ConflictException("E-mail já cadastrado");
        }

        User user = new User(
                request.email(),
                passwordEncoder.encode(request.password()),
                Role.USER
        );
        userRepository.save(user);

        return authResponse(user, HttpStatus.CREATED);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponseDTO> login(@RequestBody @Valid LoginRequestDTO request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );

        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));

        return authResponse(user, HttpStatus.OK);
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponseDTO> refresh(
            @CookieValue(name = RefreshCookieService.COOKIE_NAME, required = false) String refreshToken,
            @RequestHeader(value = "X-Requested-With", required = false) String requestedWith,
            HttpServletResponse response) {
        requireAjaxHeader(requestedWith);

        try {
            RefreshTokenService.IssuedRefreshToken rotated = refreshTokenService.rotate(refreshToken);
            String accessToken = jwtService.generateToken(rotated.user());
            ResponseCookie cookie = refreshCookieService.create(rotated.token());

            return ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE, cookie.toString())
                    .body(AuthResponseDTO.bearer(accessToken, jwtService.getExpirationSeconds()));
        } catch (InvalidRefreshTokenException ex) {
            response.addHeader(HttpHeaders.SET_COOKIE, refreshCookieService.clear().toString());
            throw ex;
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = RefreshCookieService.COOKIE_NAME, required = false) String refreshToken,
            @RequestHeader(value = "X-Requested-With", required = false) String requestedWith) {
        requireAjaxHeader(requestedWith);
        refreshTokenService.revoke(refreshToken);

        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, refreshCookieService.clear().toString())
                .build();
    }

    @SecurityRequirement(name = "bearerAuth")
    @GetMapping("/me")
    public ResponseEntity<MeResponseDTO> me(@AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(new MeResponseDTO(
                currentUser.getId(),
                currentUser.getEmail(),
                currentUser.getRole()
        ));
    }

    private ResponseEntity<AuthResponseDTO> authResponse(User user, HttpStatus status) {
        String accessToken = jwtService.generateToken(user);
        RefreshTokenService.IssuedRefreshToken refresh = refreshTokenService.issue(user);
        ResponseCookie cookie = refreshCookieService.create(refresh.token());

        return ResponseEntity.status(status)
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(AuthResponseDTO.bearer(accessToken, jwtService.getExpirationSeconds()));
    }

    private void requireAjaxHeader(String requestedWith) {
        if (!"XMLHttpRequest".equalsIgnoreCase(requestedWith)) {
            throw new AccessDeniedException("Cabeçalho X-Requested-With obrigatório");
        }
    }
}
