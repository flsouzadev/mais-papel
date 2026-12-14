package br.com.maispapel.api;

import br.com.maispapel.api.domain.Product;
import br.com.maispapel.api.dto.ProductRequestDTO;
import br.com.maispapel.api.dto.ProductResponseDTO;
import br.com.maispapel.api.repository.ProductRepository;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class) // Habilita o Mockito no JUnit 5
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository; // Simula o banco de dados

    @InjectMocks
    private ProductService productService; // Injeta o mock automaticamente no serviço

    @Test
    @DisplayName("Deve salvar e retornar um produto com sucesso usando Mock")
    void shouldCreateProductSuccessfully() {
        UUID generatedId = UUID.randomUUID();
        ProductRequestDTO requestDTO = new ProductRequestDTO("Caneta Gel", new BigDecimal("7.50"));

        Product savedProduct = new Product();
        savedProduct.setId(generatedId);
        savedProduct.setName(requestDTO.name());
        savedProduct.setPrice(requestDTO.price());

        // Ensina o mock: "Quando o save for chamado com qualquer Product, devolva savedProduct"
        when(productRepository.save(any(Product.class))).thenReturn(savedProduct);

        ProductResponseDTO response = productService.create(requestDTO);

        assertNotNull(response);
        assertEquals(generatedId, response.id());
        assertEquals("Caneta Gel", response.name());
        assertEquals(new BigDecimal("7.50"), response.price());

        // Verifica se o método save foi realmente chamado exatamente 1 vez
        verify(productRepository, times(1)).save(any(Product.class));
    }

    @Test
    @DisplayName("Deve lançar exceção ao buscar ID inexistente")
    void shouldThrowExceptionWhenProductNotFound() {
        UUID nonExistentId = UUID.randomUUID();

        // Ensina o mock a devolver Optional vazio (registro não encontrado)
        when(productRepository.findById(nonExistentId)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            productService.findById(nonExistentId);
        });

        assertEquals("Produto não encontrado", exception.getMessage());
        verify(productRepository, times(1)).findById(nonExistentId);
    }
}