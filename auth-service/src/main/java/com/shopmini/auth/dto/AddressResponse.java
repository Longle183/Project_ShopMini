package com.shopmini.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.shopmini.auth.entity.Address;

import java.time.Instant;

public record AddressResponse(
        Long id,
        Long userId,
        String recipientName,
        String phone,
        String street,
        String ward,
        String district,
        String city,
        @JsonProperty("isDefault")
        boolean isDefault,
        Instant createdAt,
        Instant updatedAt
) {

    public static AddressResponse from(Address address) {
        return new AddressResponse(
                address.getId(),
                address.getUserId(),
                address.getRecipientName(),
                address.getPhone(),
                address.getStreet(),
                address.getWard(),
                address.getDistrict(),
                address.getCity(),
                address.isDefault(),
                address.getCreatedAt(),
                address.getUpdatedAt()
        );
    }
}
