package br.com.maispapel.api.domain.enums;

/**
 * Métodos de envio do legado, com rótulos em pt-BR para exibição/CSV.
 */
public enum ShippingMethod {
    BETEL("Betel"),
    CORREIOS("Correios"),
    TATUI("Retirada Tatuí");

    private final String label;

    ShippingMethod(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
