package br.com.maispapel.api.service;

import br.com.maispapel.api.domain.Product;
import br.com.maispapel.api.domain.User;
import br.com.maispapel.api.dto.PageResponse;
import br.com.maispapel.api.dto.ProductRequestDTO;
import br.com.maispapel.api.dto.ProductResponseDTO;
import br.com.maispapel.api.exception.ResourceNotFoundException;
import br.com.maispapel.api.repository.ProductRepository;
import br.com.maispapel.api.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public ProductService(ProductRepository productRepository, UserRepository userRepository) {
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ProductResponseDTO create(ProductRequestDTO dto, UUID ownerId) {
        User owner = getUser(ownerId);
        Product product = new Product();
        product.setName(dto.name());
        product.setPrice(dto.price());
        product.setOwner(owner);

        return ProductResponseDTO.fromEntity(productRepository.save(product));
    }

    @Transactional
    public ProductResponseDTO update(UUID id, ProductRequestDTO dto, UUID ownerId) {
        Product product = productRepository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado"));

        product.setName(dto.name());
        product.setPrice(dto.price());

        return ProductResponseDTO.fromEntity(productRepository.save(product));
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponseDTO> findAll(UUID ownerId, int page, int size, String sort, String search) {
        Pageable pageable = PageRequest.of(page, size, sortOf(sort));

        Page<Product> products = (search == null || search.isBlank())
                ? productRepository.findAllByOwnerId(ownerId, pageable)
                : productRepository.findByNameContainingIgnoreCaseAndOwnerId(search.trim(), ownerId, pageable);

        return PageResponse.from(products.map(ProductResponseDTO::fromEntity));
    }

    @Transactional(readOnly = true)
    public ProductResponseDTO findById(UUID id, UUID ownerId) {
        return ProductResponseDTO.fromEntity(productRepository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado")));
    }

    @Transactional
    public void delete(UUID id, UUID ownerId) {
        if (!productRepository.existsByIdAndOwnerId(id, ownerId)) {
            throw new ResourceNotFoundException("Produto não encontrado");
        }
        productRepository.deleteById(id);
    }

    private User getUser(UUID ownerId) {
        return userRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));
    }

    private Sort sortOf(String sort) {
        if ("price".equalsIgnoreCase(sort)) {
            return Sort.by(Sort.Direction.ASC, "price");
        }
        return Sort.by(Sort.Direction.ASC, "name");
    }
}
