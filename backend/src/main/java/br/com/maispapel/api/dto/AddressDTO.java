package br.com.maispapel.api.dto;

import br.com.maispapel.api.domain.Address;

// DTO (Data Transfer Object) para a classe Address
public record AddressDTO(
    String street,
    String number,
    String complement,
    String neighborhood,
    String city,
    String state,
    String cep
) {
    // Método para converter o DTO em uma entidade Address
    public Address toEntity() {
        return new Address(street, number, complement, neighborhood, city, state, cep);
    }

    // Método para converter uma entidade Address em um DTO
    public static AddressDTO fromEntity(Address address) {
        if (address == null) return null;
        return new AddressDTO(
            address.getStreet(),
            address.getNumber(),
            address.getComplement(),
            address.getNeighborhood(),
            address.getCity(),
            address.getState(),
            address.getCep()
        );
    }
}