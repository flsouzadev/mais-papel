package br.com.maispapel.api.exception;

/**
 * Falha de um serviço externo (por exemplo, a API do Gemini). Mapeada para HTTP 502.
 */
public class ExternalServiceException extends RuntimeException {

    public ExternalServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
