package br.com.maispapel.api.dto;

import br.com.maispapel.api.domain.Client;
import br.com.maispapel.api.domain.Purchase;
import br.com.maispapel.api.domain.enums.BetelDeliveryDay;
import br.com.maispapel.api.domain.enums.ShippingMethod;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ClientResponseDTO(
    UUID id,
    Instant createdAt,
    Long version,
    String name,
    String phone,
    ShippingMethod shippingMethod,
    AddressDTO address,
    BigDecimal shippingCost,
    BetelDeliveryDay deliveryDay,
    LocalDate deliveryDate,
    BigDecimal packageHeight,
    BigDecimal packageLength,
    BigDecimal packageWidth,
    BigDecimal packageWeight,
    boolean paymentReceived,
    boolean productReady,
    boolean labelGenerated,
    boolean productPosted,
    boolean trackingFinalized,
    List<PurchaseDetailDTO> purchases
) {
    public record PurchaseDetailDTO(
        UUID purchaseId,
        UUID productId,
        String productName,
        BigDecimal unitPrice,
        Integer quantity,
        String observations
    ) {}

    public static ClientResponseDTO fromEntity(Client client) {
        var purchaseDTOs = client.getPurchases().stream()
                .map(ClientResponseDTO::toPurchaseDTO)
                .toList();

        return new ClientResponseDTO(
                client.getId(),
                client.getCreatedAt(),
                client.getVersion(),
                client.getName(),
                client.getPhone(),
                client.getShippingMethod(),
                AddressDTO.fromEntity(client.getAddress()),
                client.getShippingCost(),
                client.getDeliveryDay(),
                client.getDeliveryDate(),
                client.getPackageHeight(),
                client.getPackageLength(),
                client.getPackageWidth(),
                client.getPackageWeight(),
                client.isPaymentReceived(),
                client.isProductReady(),
                client.isLabelGenerated(),
                client.isProductPosted(),
                client.isTrackingFinalized(),
                purchaseDTOs
        );
    }

    private static PurchaseDetailDTO toPurchaseDTO(Purchase purchase) {
        UUID productId = purchase.getProduct() != null ? purchase.getProduct().getId() : null;
        return new PurchaseDetailDTO(
                purchase.getId(),
                productId,
                purchase.getProductName(),
                purchase.getUnitPrice(),
                purchase.getQuantity(),
                purchase.getObservations()
        );
    }
}
