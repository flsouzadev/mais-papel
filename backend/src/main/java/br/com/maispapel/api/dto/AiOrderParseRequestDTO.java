package br.com.maispapel.api.dto;

import jakarta.validation.constraints.NotBlank;

public record AiOrderParseRequestDTO(
    @NotBlank(message = "O texto da mensagem é obrigatório")
    String message
) {}