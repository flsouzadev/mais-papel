package br.com.maispapel.api.service;

import br.com.maispapel.api.domain.Client;
import br.com.maispapel.api.domain.Purchase;
import br.com.maispapel.api.domain.enums.ShippingMethod;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class CommissionService {

    // A regra real identificada no código legado é de 8% (0.08)
    private static final BigDecimal COMMISSION_RATE = new BigDecimal("0.08");

    // Calcula a comissão de um cliente com base no valor total dos produtos comprados, excluindo o valor do frete.
    public BigDecimal calculateCommission(Client client) {
        if (client == null || client.getPurchases() == null || client.getPurchases().isEmpty()) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        // Soma total dos itens comprados: soma de (unitPrice * quantity)
        BigDecimal totalProductsValue = client.getPurchases().stream()
                .map(p -> p.getUnitPrice().multiply(BigDecimal.valueOf(p.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // O valor do frete dos Correios é explicitamente excluído da base de cálculo
        BigDecimal commission = totalProductsValue.multiply(COMMISSION_RATE);

        return commission.setScale(2, RoundingMode.HALF_UP);
    }
}