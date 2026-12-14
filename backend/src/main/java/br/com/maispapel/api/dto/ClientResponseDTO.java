package br.com.maispapel.api.dto;

import br.com.maispapel.api.domain.Client;
import br.com.maispapel.api.domain.enums.ShippingMethod;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ClientResponseDTO(
    UUID id,
    String name,
    String phone,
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
    List<PurchaseDetailDTO> purchases
) {
    public record PurchaseDetailDTO(UUID purchaseId, UUID productId, String productName, BigDecimal unitPrice, Integer quantity, String observations) {}

    public static ClientResponseDTO fromEntity(Client client) {
        var purchaseDTOs = client.getPurchases().stream()
            .map(p -> new PurchaseDetailDTO(
                p.getId(),
                p.getProduct().getId(),
                p.getProduct().getName(),
                p.getUnitPrice(),
                p.getQuantity(),
                p.getObservations()
            ))
            .toList();

        return new ClientResponseDTO(
            client.getId(),
            client.getName(),
            client.getPhone(),
            client.getShippingMethod(),
            AddressDTO.fromEntity(client.getAddress()),
            client.getShippingCost(),
            client.getDeliveryDay(),
            client.getDeliveryDate(),
            client.isPaymentReceived(),
            client.isProductReady(),
            client.isLabelGenerated(),
            client.isProductPosted(),
            client.isTrackingFinalized(),
            purchaseDTOs
        );
    }
}