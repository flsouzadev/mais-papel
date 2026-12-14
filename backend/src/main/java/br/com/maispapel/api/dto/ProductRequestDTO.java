package br.com.maispapel.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;

public record ProductRequestDTO(
    @NotBlank(message = "O nome do produto é obrigatório")
    @Size(min = 2, message = "O nome deve ter no mínimo 2 caracteres")
    String name,

    @NotNull(message = "O preço do produto é obrigatório")
    @DecimalMin(value = "0.01", message = "O preço deve ser maior que zero")
    BigDecimal price
) {}
