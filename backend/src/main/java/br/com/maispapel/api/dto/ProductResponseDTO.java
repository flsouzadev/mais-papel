package br.com.maispapel.api.dto;

import br.com.maispapel.api.domain.Product;

import java.math.BigDecimal;
import java.util.UUID;


public record ProductResponseDTO(
    UUID id,
    String name,
    BigDecimal price
) {
    public static ProductResponseDTO fromEntity(Product product) {
        return new ProductResponseDTO(
            product.getId(),
            product.getName(),
            product.getPrice()
        );
    }
}