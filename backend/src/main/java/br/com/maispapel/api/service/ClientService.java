package br.com.maispapel.api.service;

import br.com.maispapel.api.domain.Client;
import br.com.maispapel.api.domain.Product;
import br.com.maispapel.api.domain.Purchase;
import br.com.maispapel.api.dto.ClientRequestDTO;
import br.com.maispapel.api.dto.ClientResponseDTO;
import br.com.maispapel.api.exception.ResourceNotFoundException;
import br.com.maispapel.api.repository.ClientRepository;
import br.com.maispapel.api.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class ClientService {

    private final ClientRepository clientRepository;
    private final ProductRepository productRepository;

    public ClientService(ClientRepository clientRepository, ProductRepository productRepository) {
        this.clientRepository = clientRepository;
        this.productRepository = productRepository;
    }

    @Transactional
    public ClientResponseDTO create(ClientRequestDTO dto) {
        Client client = new Client();
        mapDtoToEntity(dto, client);

        if (dto.purchases() != null) {
            for (var item : dto.purchases()) {
                Product product = productRepository.findById(item.productId())
                        .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado: " + item.productId()));
                Purchase purchase = new Purchase();
                purchase.setProduct(product);
                purchase.setUnitPrice(item.unitPrice());
                purchase.setQuantity(item.quantity());
                purchase.setObservations(item.observations());
                client.addPurchase(purchase);
            }
        }

        Client saved = clientRepository.save(client);
        return ClientResponseDTO.fromEntity(saved);
    }

    @Transactional
    public ClientResponseDTO update(UUID id, ClientRequestDTO dto) {
        Client client = clientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente não encontrado"));

        mapDtoToEntity(dto, client);

        // Resolução da falha do legado: sincronização atómica da lista de compras
        client.getPurchases().clear();
        if (dto.purchases() != null) {
            for (var item : dto.purchases()) {
                Product product = productRepository.findById(item.productId())
                        .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado: " + item.productId()));
                Purchase purchase = new Purchase();
                purchase.setProduct(product);
                purchase.setUnitPrice(item.unitPrice());
                purchase.setQuantity(item.quantity());
                purchase.setObservations(item.observations());
                client.addPurchase(purchase);
            }
        }

        Client updated = clientRepository.save(client);
        return ClientResponseDTO.fromEntity(updated);
    }

    @Transactional(readOnly = true)
    public List<ClientResponseDTO> findAll() {
        // Utiliza consulta otimizada para evitar N+1 queries
        return clientRepository.findAllWithPurchasesAndProducts()
                .stream()
                .map(ClientResponseDTO::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public ClientResponseDTO findById(UUID id) {
        Client client = clientRepository.findByIdWithPurchasesAndProducts(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente não encontrado"));
        return ClientResponseDTO.fromEntity(client);
    }

    @Transactional
    public void delete(UUID id) {
        if (!clientRepository.existsById(id)) {
            throw new ResourceNotFoundException("Cliente não encontrado");
        }
        clientRepository.deleteById(id);
    }

    private void mapDtoToEntity(ClientRequestDTO dto, Client client) {
        client.setName(dto.name());
        client.setPhone(dto.phone());
        client.setShippingMethod(dto.shippingMethod());
        client.setShippingCost(dto.shippingCost());
        client.setDeliveryDay(dto.deliveryDay());
        client.setDeliveryDate(dto.deliveryDate());
        client.setPaymentReceived(dto.paymentReceived());
        client.setProductReady(dto.productReady());
        client.setLabelGenerated(dto.labelGenerated());
        client.setProductPosted(dto.productPosted());
        client.setTrackingFinalized(dto.trackingFinalized());

        if (dto.address() != null) {
            client.setAddress(dto.address().toEntity());
        }
    }
}