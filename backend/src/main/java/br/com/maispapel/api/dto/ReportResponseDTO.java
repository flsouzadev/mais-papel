package br.com.maispapel.api.dto;

import br.com.maispapel.api.domain.enums.ShippingMethod;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ReportResponseDTO(
    LocalDate from,
    LocalDate to,
    Summary summary,
    List<ShippingMethodReportDTO> byShippingMethod,
    List<ClientReportDTO> clients
) {
    public record Summary(long clients, BigDecimal totalSales, BigDecimal totalCommissions) {}

    public record ShippingMethodReportDTO(
        ShippingMethod method,
        long clients,
        BigDecimal totalSales,
        BigDecimal totalCommissions
    ) {}

    public record ClientReportDTO(
        UUID id,
        String name,
        String phone,
        ShippingMethod shippingMethod,
        int purchaseCount,
        BigDecimal totalAmount,
        BigDecimal commission,
        boolean finished,
        LocalDate createdAt
    ) {}
}
