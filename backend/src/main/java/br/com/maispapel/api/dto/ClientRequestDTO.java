package br.com.maispapel.api.dto;

import br.com.maispapel.api.domain.enums.BetelDeliveryDay;
import br.com.maispapel.api.domain.enums.ShippingMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ClientRequestDTO(
    @NotBlank(message = "O nome é obrigatório")
    @Size(max = 255, message = "O nome deve ter no máximo 255 caracteres")
    String name,

    @NotBlank(message = "O telefone é obrigatório")
    @Size(max = 20, message = "O telefone deve ter no máximo 20 caracteres")
    String phone,

    @NotNull(message = "O método de envio é obrigatório")
    ShippingMethod shippingMethod,

    AddressDTO address,

    @DecimalMin(value = "0.00", message = "O custo de envio não pode ser negativo")
    BigDecimal shippingCost,

    BetelDeliveryDay deliveryDay,
    LocalDate deliveryDate,

    @DecimalMin(value = "0.00", message = "A altura do pacote não pode ser negativa")
    BigDecimal packageHeight,

    @DecimalMin(value = "0.00", message = "O comprimento do pacote não pode ser negativo")
    BigDecimal packageLength,

    @DecimalMin(value = "0.00", message = "A largura do pacote não pode ser negativa")
    BigDecimal packageWidth,

    @DecimalMin(value = "0.00", message = "O peso do pacote não pode ser negativo")
    BigDecimal packageWeight,

    boolean paymentReceived,
    boolean productReady,
    boolean labelGenerated,
    boolean productPosted,
    boolean trackingFinalized,

    @NotEmpty(message = "Informe ao menos uma compra")
    @Valid
    List<PurchaseItemDTO> purchases
) {}
