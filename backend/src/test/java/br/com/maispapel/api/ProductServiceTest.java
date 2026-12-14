package br.com.maispapel.api;

import br.com.maispapel.api.domain.Product;
import br.com.maispapel.api.domain.User;
import br.com.maispapel.api.domain.enums.Role;
import br.com.maispapel.api.dto.ProductRequestDTO;
import br.com.maispapel.api.dto.ProductResponseDTO;
import br.com.maispapel.api.exception.ResourceNotFoundException;
import br.com.maispapel.api.repository.ProductRepository;
import br.com.maispapel.api.repository.UserRepository;
import br.com.maispapel.api.service.ProductService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ProductService productService;

    private final UUID ownerId = UUID.randomUUID();

    @Test
    @DisplayName("Deve salvar e retornar um produto com sucesso usando Mock")
    void shouldCreateProductSuccessfully() {
        UUID generatedId = UUID.randomUUID();
        ProductRequestDTO requestDTO = new ProductRequestDTO("Caneta Gel", new BigDecimal("7.50"));
        User owner = new User("owner@teste.local", "hash", Role.USER);

        Product savedProduct = new Product();
        savedProduct.setId(generatedId);
        savedProduct.setName(requestDTO.name());
        savedProduct.setPrice(requestDTO.price());
        savedProduct.setOwner(owner);

        when(userRepository.findById(ownerId)).thenReturn(Optional.of(owner));
        when(productRepository.save(any(Product.class))).thenReturn(savedProduct);

        ProductResponseDTO response = productService.create(requestDTO, ownerId);

        assertNotNull(response);
        assertEquals(generatedId, response.id());
        assertEquals("Caneta Gel", response.name());
        assertEquals(new BigDecimal("7.50"), response.price());

        verify(productRepository, times(1)).save(any(Product.class));
    }

    @Test
    @DisplayName("Deve lançar exceção ao buscar ID inexistente do dono")
    void shouldThrowExceptionWhenProductNotFound() {
        UUID nonExistentId = UUID.randomUUID();

        when(productRepository.findByIdAndOwnerId(nonExistentId, ownerId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> productService.findById(nonExistentId, ownerId)
        );

        assertEquals("Produto não encontrado", exception.getMessage());
        verify(productRepository, times(1)).findByIdAndOwnerId(nonExistentId, ownerId);
    }

    @Test
    @DisplayName("Deve atualizar um produto que pertence ao dono")
    void shouldUpdateProduct() {
        UUID id = UUID.randomUUID();
        Product existing = new Product();
        existing.setId(id);
        existing.setName("Antigo");
        existing.setPrice(new BigDecimal("1.00"));

        when(productRepository.findByIdAndOwnerId(id, ownerId)).thenReturn(Optional.of(existing));
        when(productRepository.save(existing)).thenReturn(existing);

        ProductResponseDTO response = productService.update(
                id,
                new ProductRequestDTO("Novo", new BigDecimal("2.50")),
                ownerId
        );

        assertEquals("Novo", response.name());
        assertEquals(new BigDecimal("2.50"), response.price());
    }
}
