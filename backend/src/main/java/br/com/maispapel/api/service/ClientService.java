package br.com.maispapel.api.service;

import br.com.maispapel.api.domain.Client;
import br.com.maispapel.api.domain.Product;
import br.com.maispapel.api.domain.Purchase;
import br.com.maispapel.api.domain.User;
import br.com.maispapel.api.dto.AddressDTO;
import br.com.maispapel.api.dto.ClientRequestDTO;
import br.com.maispapel.api.dto.ClientResponseDTO;
import br.com.maispapel.api.dto.ClientStatusUpdateDTO;
import br.com.maispapel.api.dto.PurchaseItemDTO;
import br.com.maispapel.api.exception.BusinessRuleException;
import br.com.maispapel.api.exception.ConflictException;
import br.com.maispapel.api.exception.ResourceNotFoundException;
import br.com.maispapel.api.repository.ClientRepository;
import br.com.maispapel.api.repository.ProductRepository;
import br.com.maispapel.api.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class ClientService {

    private final ClientRepository clientRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public ClientService(ClientRepository clientRepository,
                         ProductRepository productRepository,
                         UserRepository userRepository) {
        this.clientRepository = clientRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ClientResponseDTO create(ClientRequestDTO dto, UUID ownerId) {
        validateShippingDetails(dto);
        validateStatusPipeline(
                dto.paymentReceived(),
                dto.productReady(),
                dto.labelGenerated(),
                dto.productPosted(),
                dto.trackingFinalized()
        );
        User owner = getUser(ownerId);

        Client client = new Client();
        client.setOwner(owner);
        mapDtoToEntity(dto, client);
        replacePurchases(client, dto.purchases(), ownerId);

        return ClientResponseDTO.fromEntity(clientRepository.saveAndFlush(client));
    }

    @Transactional
    public ClientResponseDTO update(UUID id, ClientRequestDTO dto, UUID ownerId) {
        validateShippingDetails(dto);
        validateStatusPipeline(
                dto.paymentReceived(),
                dto.productReady(),
                dto.labelGenerated(),
                dto.productPosted(),
                dto.trackingFinalized()
        );

        Client client = clientRepository.findByIdAndOwnerIdWithPurchases(id, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente não encontrado"));

        mapDtoToEntity(dto, client);
        client.getPurchases().clear();
        replacePurchases(client, dto.purchases(), ownerId);

        return ClientResponseDTO.fromEntity(clientRepository.saveAndFlush(client));
    }

    @Transactional
    public ClientResponseDTO updateStatus(UUID id, ClientStatusUpdateDTO dto, UUID ownerId) {
        Client client = clientRepository.findByIdAndOwnerIdWithPurchases(id, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente não encontrado"));

        if (dto.version() == null || !dto.version().equals(client.getVersion())) {
            throw new ConflictException(
                    "O cliente foi atualizado por outra pessoa. Recarregue e tente novamente.");
        }

        validateStatusPipeline(
                dto.paymentReceived(),
                dto.productReady(),
                dto.labelGenerated(),
                dto.productPosted(),
                dto.trackingFinalized()
        );

        client.setPaymentReceived(dto.paymentReceived());
        client.setProductReady(dto.productReady());
        client.setLabelGenerated(dto.labelGenerated());
        client.setProductPosted(dto.productPosted());
        client.setTrackingFinalized(dto.trackingFinalized());

        return ClientResponseDTO.fromEntity(clientRepository.saveAndFlush(client));
    }

    @Transactional(readOnly = true)
    public List<ClientResponseDTO> findAll(UUID ownerId) {
        return clientRepository.findAllByOwnerIdWithPurchases(ownerId)
                .stream()
                .map(ClientResponseDTO::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public ClientResponseDTO findById(UUID id, UUID ownerId) {
        return ClientResponseDTO.fromEntity(clientRepository.findByIdAndOwnerIdWithPurchases(id, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente não encontrado")));
    }

    @Transactional
    public void delete(UUID id, UUID ownerId) {
        if (!clientRepository.existsByIdAndOwnerId(id, ownerId)) {
            throw new ResourceNotFoundException("Cliente não encontrado");
        }
        clientRepository.deleteById(id);
    }

    private void replacePurchases(Client client, List<PurchaseItemDTO> items, UUID ownerId) {
        if (items == null || items.isEmpty()) {
            throw new BusinessRuleException("Informe ao menos uma compra");
        }

        for (PurchaseItemDTO item : items) {
            Product product = productRepository.findByIdAndOwnerId(item.productId(), ownerId)
                    .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado: " + item.productId()));

            Purchase purchase = new Purchase();
            purchase.setProduct(product);
            purchase.setProductName(product.getName());
            purchase.setUnitPrice(item.unitPrice());
            purchase.setQuantity(item.quantity());
            purchase.setObservations(item.observations());
            client.addPurchase(purchase);
        }
    }

    private void mapDtoToEntity(ClientRequestDTO dto, Client client) {
        client.setName(dto.name());
        client.setPhone(dto.phone());
        client.setShippingMethod(dto.shippingMethod());
        client.setShippingCost(dto.shippingCost());
        client.setDeliveryDay(dto.deliveryDay());
        client.setDeliveryDate(dto.deliveryDate());
        client.setPackageHeight(dto.packageHeight());
        client.setPackageLength(dto.packageLength());
        client.setPackageWidth(dto.packageWidth());
        client.setPackageWeight(dto.packageWeight());
        client.setPaymentReceived(dto.paymentReceived());
        client.setProductReady(dto.productReady());
        client.setLabelGenerated(dto.labelGenerated());
        client.setProductPosted(dto.productPosted());
        client.setTrackingFinalized(dto.trackingFinalized());
        client.setAddress(dto.address() != null ? dto.address().toEntity() : null);
    }

    private void validateShippingDetails(ClientRequestDTO dto) {
        if (dto.shippingMethod() == null) {
            throw new BusinessRuleException("O método de envio é obrigatório");
        }

        switch (dto.shippingMethod()) {
            case BETEL -> {
                if (dto.deliveryDay() == null) {
                    throw new BusinessRuleException("Dia de entrega é obrigatório para envio Betel");
                }
                if (dto.deliveryDate() == null) {
                    throw new BusinessRuleException("Data de entrega é obrigatória para envio Betel");
                }
            }
            case CORREIOS -> {
                AddressDTO address = dto.address();
                if (address == null) {
                    throw new BusinessRuleException("Endereço é obrigatório para envio pelos Correios");
                }
                if (isBlank(address.street()) || isBlank(address.number()) || isBlank(address.neighborhood())
                        || isBlank(address.city()) || isBlank(address.state()) || isBlank(address.cep())) {
                    throw new BusinessRuleException(
                            "Preencha rua, número, bairro, cidade, UF e CEP para envio pelos Correios");
                }
                if (dto.shippingCost() == null || dto.shippingCost().signum() < 0) {
                    throw new BusinessRuleException("Custo de envio inválido para Correios");
                }
                ensureNonNegative(dto.packageHeight(), "Altura do pacote");
                ensureNonNegative(dto.packageLength(), "Comprimento do pacote");
                ensureNonNegative(dto.packageWidth(), "Largura do pacote");
                ensureNonNegative(dto.packageWeight(), "Peso do pacote");
            }
            case TATUI -> {
                // Retirada não exige dados de envio.
            }
        }
    }

    private void validateStatusPipeline(boolean... flags) {
        boolean pendingSeen = false;
        for (boolean flag : flags) {
            if (pendingSeen && flag) {
                throw new BusinessRuleException("As etapas devem ser concluídas em ordem");
            }
            if (!flag) {
                pendingSeen = true;
            }
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private void ensureNonNegative(BigDecimal value, String field) {
        if (value != null && value.signum() < 0) {
            throw new BusinessRuleException(field + " não pode ser negativo");
        }
    }

    private User getUser(UUID ownerId) {
        return userRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));
    }
}
