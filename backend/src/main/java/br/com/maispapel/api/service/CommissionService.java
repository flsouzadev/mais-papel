package br.com.maispapel.api.service;

import br.com.maispapel.api.domain.Client;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class CommissionService {

    // A regra real identificada no código legado é de 8% (0.08).
    private static final BigDecimal COMMISSION_RATE = new BigDecimal("0.08");

    /**
     * Calcula a comissão sobre o subtotal de produtos. O frete nunca entra na base.
     */
    public BigDecimal calculateCommission(BigDecimal productsTotal) {
        if (productsTotal == null || productsTotal.signum() == 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return productsTotal.multiply(COMMISSION_RATE).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal calculateCommission(Client client) {
        if (client == null || client.getPurchases() == null || client.getPurchases().isEmpty()) {
            return calculateCommission(BigDecimal.ZERO);
        }

        BigDecimal totalProductsValue = client.getPurchases().stream()
                .map(p -> p.getUnitPrice().multiply(BigDecimal.valueOf(p.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return calculateCommission(totalProductsValue);
    }
}