package br.com.maispapel.api.config;

import br.com.maispapel.api.service.RateLimitService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Rate limit por IP nos endpoints sensíveis: login, cadastro, refresh e IA.
 */
@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    private final RateLimitService rateLimitService;
    private final ObjectMapper objectMapper;
    private final boolean enabled;
    private final int loginLimit;
    private final int registerLimit;
    private final int refreshLimit;
    private final int aiLimit;
    private final Duration window;

    public RateLimitInterceptor(RateLimitService rateLimitService,
                                ObjectMapper objectMapper,
                                @Value("${app.rate-limit.enabled:true}") boolean enabled,
                                @Value("${app.rate-limit.login-limit:10}") int loginLimit,
                                @Value("${app.rate-limit.register-limit:5}") int registerLimit,
                                @Value("${app.rate-limit.refresh-limit:30}") int refreshLimit,
                                @Value("${app.rate-limit.ai-limit:10}") int aiLimit,
                                @Value("${app.rate-limit.window-seconds:60}") long windowSeconds) {
        this.rateLimitService = rateLimitService;
        this.objectMapper = objectMapper;
        this.enabled = enabled;
        this.loginLimit = loginLimit;
        this.registerLimit = registerLimit;
        this.refreshLimit = refreshLimit;
        this.aiLimit = aiLimit;
        this.window = Duration.ofSeconds(windowSeconds);
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if (!enabled) {
            return true;
        }

        String path = request.getRequestURI();
        String bucket;
        int limit;

        if (path.equals("/api/v1/auth/login")) {
            bucket = "login";
            limit = loginLimit;
        } else if (path.equals("/api/v1/auth/register")) {
            bucket = "register";
            limit = registerLimit;
        } else if (path.equals("/api/v1/auth/refresh")) {
            bucket = "refresh";
            limit = refreshLimit;
        } else if (path.startsWith("/api/v1/ai/")) {
            bucket = "ai";
            limit = aiLimit;
        } else {
            return true;
        }

        String key = bucket + ":" + request.getRemoteAddr();
        if (rateLimitService.tryAcquire(key, limit, window)) {
            return true;
        }

        Map<String, Object> problem = new LinkedHashMap<>();
        problem.put("title", "Limite de requisições excedido");
        problem.put("status", HttpStatus.TOO_MANY_REQUESTS.value());
        problem.put("detail", "Muitas requisições. Tente novamente em instantes.");
        problem.put("instance", path);
        problem.put("timestamp", Instant.now().toString());

        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(window.toSeconds()));
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), problem);
        return false;
    }
}
