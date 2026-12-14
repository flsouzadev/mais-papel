package br.com.maispapel.api.service;

import br.com.maispapel.api.domain.Client;
import br.com.maispapel.api.domain.enums.ShippingMethod;
import br.com.maispapel.api.dto.ReportResponseDTO;
import br.com.maispapel.api.exception.BusinessRuleException;
import br.com.maispapel.api.repository.ClientRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ReportService {

    private static final ZoneId REPORT_ZONE = ZoneId.of("America/Sao_Paulo");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String CSV_HEADER =
            "Nome,Telefone,Método de Envio,Total,Comissão,Finalizado,Data de Cadastro";

    private final ClientRepository clientRepository;
    private final CommissionService commissionService;

    public ReportService(ClientRepository clientRepository, CommissionService commissionService) {
        this.clientRepository = clientRepository;
        this.commissionService = commissionService;
    }

    @Transactional(readOnly = true)
    public ReportResponseDTO generate(UUID ownerId, LocalDate from, LocalDate to) {
        Period period = resolvePeriod(from, to);
        List<Client> clients = clientRepository.findForReport(
                ownerId,
                period.fromInstant(),
                period.toExclusiveInstant()
        );

        List<ReportResponseDTO.ClientReportDTO> clientReports = clients.stream()
                .map(this::toClientReport)
                .toList();

        BigDecimal totalSales = clientReports.stream()
                .map(ReportResponseDTO.ClientReportDTO::totalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalCommissions = clientReports.stream()
                .map(ReportResponseDTO.ClientReportDTO::commission)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<ShippingMethod, List<ReportResponseDTO.ClientReportDTO>> byMethod = clientReports.stream()
                .collect(Collectors.groupingBy(ReportResponseDTO.ClientReportDTO::shippingMethod));

        List<ReportResponseDTO.ShippingMethodReportDTO> methodReports = Arrays.stream(ShippingMethod.values())
                .map(method -> {
                    List<ReportResponseDTO.ClientReportDTO> methodClients =
                            byMethod.getOrDefault(method, List.of());
                    BigDecimal methodSales = methodClients.stream()
                            .map(ReportResponseDTO.ClientReportDTO::totalAmount)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    BigDecimal methodCommissions = methodClients.stream()
                            .map(ReportResponseDTO.ClientReportDTO::commission)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    return new ReportResponseDTO.ShippingMethodReportDTO(
                            method,
                            methodClients.size(),
                            methodSales,
                            methodCommissions
                    );
                })
                .toList();

        return new ReportResponseDTO(
                period.from(),
                period.to(),
                new ReportResponseDTO.Summary(clientReports.size(), totalSales, totalCommissions),
                methodReports,
                clientReports
        );
    }

    @Transactional(readOnly = true)
    public CsvReport csv(UUID ownerId, LocalDate from, LocalDate to) {
        ReportResponseDTO report = generate(ownerId, from, to);

        StringBuilder csv = new StringBuilder("﻿");
        csv.append(CSV_HEADER).append('\n');
        for (ReportResponseDTO.ClientReportDTO client : report.clients()) {
            csv.append(csvValue(client.name())).append(',')
                    .append(csvValue(client.phone())).append(',')
                    .append(csvValue(client.shippingMethod().getLabel())).append(',')
                    .append(money(client.totalAmount())).append(',')
                    .append(money(client.commission())).append(',')
                    .append(client.finished() ? "Sim" : "Não").append(',')
                    .append(csvValue(client.createdAt().format(DATE_FORMAT)))
                    .append('\n');
        }

        String filename = "relatorio_vendas_" + report.from() + "_a_" + report.to() + ".csv";
        return new CsvReport(filename, csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    public record CsvReport(String filename, byte[] content) {}

    private ReportResponseDTO.ClientReportDTO toClientReport(Client client) {
        BigDecimal totalAmount = client.getPurchases().stream()
                .map(purchase -> purchase.getUnitPrice().multiply(BigDecimal.valueOf(purchase.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        boolean finished = client.isPaymentReceived()
                && client.isProductReady()
                && client.isLabelGenerated()
                && client.isProductPosted()
                && client.isTrackingFinalized();

        LocalDate createdAt = client.getCreatedAt() != null
                ? client.getCreatedAt().atZone(REPORT_ZONE).toLocalDate()
                : LocalDate.now(REPORT_ZONE);

        return new ReportResponseDTO.ClientReportDTO(
                client.getId(),
                client.getName(),
                client.getPhone(),
                client.getShippingMethod(),
                client.getPurchases().size(),
                totalAmount,
                commissionService.calculateCommission(totalAmount),
                finished,
                createdAt
        );
    }

    private Period resolvePeriod(LocalDate from, LocalDate to) {
        LocalDate today = LocalDate.now(REPORT_ZONE);
        LocalDate effectiveTo = to != null ? to : today;
        LocalDate effectiveFrom = from != null ? from : effectiveTo.minusDays(7);

        if (effectiveFrom.isAfter(effectiveTo)) {
            throw new BusinessRuleException("A data inicial não pode ser posterior à data final");
        }

        Instant fromInstant = effectiveFrom.atStartOfDay(REPORT_ZONE).toInstant();
        Instant toExclusiveInstant = effectiveTo.plusDays(1).atStartOfDay(REPORT_ZONE).toInstant();
        return new Period(effectiveFrom, effectiveTo, fromInstant, toExclusiveInstant);
    }

    private record Period(LocalDate from, LocalDate to, Instant fromInstant, Instant toExclusiveInstant) {}

    private String csvValue(String value) {
        String safe = value == null ? "" : value.replace("\"", "\"\"");
        return "\"" + safe + "\"";
    }

    private String money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
