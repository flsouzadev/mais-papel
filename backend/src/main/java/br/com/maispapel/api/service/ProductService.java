package br.com.maispapel.api.service;

import br.com.maispapel.api.domain.Product;
import br.com.maispapel.api.dto.ProductRequestDTO;
import br.com.maispapel.api.dto.ProductResponseDTO;
import br.com.maispapel.api.exception.ResourceNotFoundException;
import br.com.maispapel.api.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ProductService {
    
    private final ProductRepository productRepository;

    // Injeção de dependência automática pelo Spring via construtor
    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional
    public ProductResponseDTO create(ProductRequestDTO dto) {
        Product product = new Product();
        product.setName(dto.name());
        product.setPrice(dto.price());

        Product saved = productRepository.save(product);
        return ProductResponseDTO.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public List<ProductResponseDTO> findAll() {
        return productRepository.findAll()
                .stream()
                .map(ProductResponseDTO::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponseDTO findById(UUID id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado"));
        return ProductResponseDTO.fromEntity(product);
    }

    @Transactional
    public void delete(UUID id) {
        if (!productRepository.existsById(id)) {
            throw new ResourceNotFoundException("Produto não encontrado");
        }
        productRepository.deleteById(id);
    }
}
