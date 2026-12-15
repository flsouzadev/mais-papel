package br.com.maispapel.api.exception;

/**
 * Refresh token ausente, inválido, expirado ou reutilizado. Mapeada para HTTP 401.
 */
public class InvalidRefreshTokenException extends RuntimeException {

    public InvalidRefreshTokenException(String message) {
        super(message);
    }
}
