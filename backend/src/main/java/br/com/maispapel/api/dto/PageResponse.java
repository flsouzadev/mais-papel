package br.com.maispapel.api.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Resposta de paginação estável para a API, sem acoplar o contrato ao JSON interno do Spring Data.
 */
public record PageResponse<T>(
    List<T> content,
    int page,
    int size,
    long totalElements,
    int totalPages,
    boolean last
) {
    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast()
        );
    }
}
