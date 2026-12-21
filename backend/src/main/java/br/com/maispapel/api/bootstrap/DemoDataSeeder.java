package br.com.maispapel.api.bootstrap;

import br.com.maispapel.api.domain.Client;
import br.com.maispapel.api.domain.Product;
import br.com.maispapel.api.domain.Purchase;
import br.com.maispapel.api.domain.User;
import br.com.maispapel.api.domain.enums.BetelDeliveryDay;
import br.com.maispapel.api.domain.enums.Role;
import br.com.maispapel.api.domain.enums.ShippingMethod;
import br.com.maispapel.api.repository.ClientRepository;
import br.com.maispapel.api.repository.ProductRepository;
import br.com.maispapel.api.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Dados de demonstração apenas no perfil dev. Nunca roda em produção.
 * Desative com SEED_DEMO_DATA=false.
 */
@Component
@Profile({"dev", "demo"})
@ConditionalOnProperty(prefix = "app", name = "seed-demo-data", havingValue = "true", matchIfMissing = true)
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);
    private static final String DEMO_EMAIL = "demo@maispapel.local";
    private static final String DEMO_PASSWORD = "demo12345";

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final ClientRepository clientRepository;
    private final PasswordEncoder passwordEncoder;

    public DemoDataSeeder(UserRepository userRepository,
                          ProductRepository productRepository,
                          ClientRepository clientRepository,
                          PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.clientRepository = clientRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.existsByEmail(DEMO_EMAIL)) {
            return;
        }

        User owner = userRepository.save(new User(
                DEMO_EMAIL,
                passwordEncoder.encode(DEMO_PASSWORD),
                Role.USER
        ));

        Product caderno = new Product();
        caderno.setName("Caderno A5");
        caderno.setPrice(new BigDecimal("24.90"));
        caderno.setOwner(owner);
        caderno = productRepository.save(caderno);

        Product caneta = new Product();
        caneta.setName("Caneta Gel");
        caneta.setPrice(new BigDecimal("7.50"));
        caneta.setOwner(owner);
        productRepository.save(caneta);

        Client client = new Client();
        client.setOwner(owner);
        client.setName("Cliente Demonstração");
        client.setPhone("(11) 91234-5678");
        client.setShippingMethod(ShippingMethod.BETEL);
        client.setDeliveryDay(BetelDeliveryDay.MONDAY);
        client.setDeliveryDate(LocalDate.now().plusDays(2));
        client.setPaymentReceived(true);
        client.setProductReady(false);
        client.setLabelGenerated(false);
        client.setProductPosted(false);
        client.setTrackingFinalized(false);

        Purchase purchase = new Purchase();
        purchase.setProduct(caderno);
        purchase.setProductName(caderno.getName());
        purchase.setUnitPrice(caderno.getPrice());
        purchase.setQuantity(2);
        purchase.setObservations("Pedido de demonstração");
        client.addPurchase(purchase);

        clientRepository.save(client);

        log.info("Dados de demonstração criados. Login: {}", DEMO_EMAIL);
    }
}
