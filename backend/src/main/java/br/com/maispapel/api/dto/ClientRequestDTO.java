package br.com.maispapel.api.dto;

import br.com.maispapel.api.domain.enums.ShippingMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ClientRequestDTO(
    @NotBlank(message = "O nome é obrigatório")
    String name,

    @NotBlank(message = "O contacto telefónico é obrigatório")
    String phone,

    @NotNull(message = "O método de envio é obrigatório")
    ShippingMethod shippingMethod,

    AddressDTO address,
    BigDecimal shippingCost,
    String deliveryDay,
    LocalDate deliveryDate,

    boolean paymentReceived,
    boolean productReady,
    boolean labelGenerated,
    boolean productPosted,
    boolean trackingFinalized,

    @Valid
    List<PurchaseItemDTO> purchases
) {}