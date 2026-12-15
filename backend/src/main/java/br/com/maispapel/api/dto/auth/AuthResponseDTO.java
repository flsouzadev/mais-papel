package br.com.maispapel.api.dto.auth;

public record AuthResponseDTO(String token, String tokenType, long expiresIn) {

    public static AuthResponseDTO bearer(String token, long expiresInSeconds) {
        return new AuthResponseDTO(token, "Bearer", expiresInSeconds);
    }
}
