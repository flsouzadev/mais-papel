package br.com.maispapel.api.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Atualização do pipeline de status. A versão é obrigatória para controle de concorrência otimista.
 */
public record ClientStatusUpdateDTO(
    @NotNull(message = "A versão do cliente é obrigatória")
    Long version,

    boolean paymentReceived,
    boolean productReady,
    boolean labelGenerated,
    boolean productPosted,
    boolean trackingFinalized
) {}
