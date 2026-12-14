package br.com.maispapel.api.exception;

/**
 * Conflito com o estado atual do recurso (e-mail duplicado, lock otimista etc.). HTTP 409.
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
