package br.com.maispapel.api.exception;

/**
 * Entrada válida em formato, mas que viola uma regra de negócio. Mapeada para HTTP 422.
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
