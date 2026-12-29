package com.shopmini.auth.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.shopmini.auth.dto.AddressRequest;
import com.shopmini.auth.dto.AddressResponse;
import com.shopmini.auth.entity.Address;
import com.shopmini.auth.repository.AddressRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AddressServiceTest {

    @Mock
    private AddressRepository addressRepository;

    private AddressService addressService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        addressService = new AddressService(addressRepository);
        objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
    }

    @Test
    void updateAddress_whenSettingDefault_clearsOnlyOtherDefaults() {
        Address existing = new Address();
        existing.setId(42L);
        existing.setUserId(7L);
        existing.setRecipientName("Nguyễn Văn Khách");
        existing.setPhone("0901234567");
        existing.setStreet("123 Nguyễn Huệ");
        existing.setCity("TP. Hồ Chí Minh");
        existing.setDefault(true);

        AddressRequest request = new AddressRequest(
                "Nguyễn Văn Khách",
                "0901234567",
                "456 Lê Lợi",
                "Phường Bến Thành",
                "Quận 1",
                "TP. Hồ Chí Minh",
                true
        );

        when(addressRepository.findById(42L)).thenReturn(Optional.of(existing));
        when(addressRepository.save(any(Address.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AddressResponse response = addressService.updateAddress(7L, 42L, request);

        verify(addressRepository).clearOtherDefaultsForUser(7L, 42L);
        verify(addressRepository, never()).clearDefaultForUser(any());
        assertThat(response.isDefault()).isTrue();
        assertThat(response.street()).isEqualTo("456 Lê Lợi");
    }

    @Test
    void addressDtos_serializeAndDeserializeIsDefaultPropertyName() throws Exception {
        String requestJson = """
                {
                  "recipientName": "Nguyễn Văn Khách",
                  "phone": "0901234567",
                  "street": "123 Nguyễn Huệ",
                  "ward": "Phường Bến Nghé",
                  "district": "Quận 1",
                  "city": "TP. Hồ Chí Minh",
                  "isDefault": true
                }
                """;

        AddressRequest parsedRequest = objectMapper.readValue(requestJson, AddressRequest.class);
        assertThat(parsedRequest.isDefault()).isTrue();

        AddressResponse response = new AddressResponse(
                1L,
                7L,
                "Nguyễn Văn Khách",
                "0901234567",
                "123 Nguyễn Huệ",
                "Phường Bến Nghé",
                "Quận 1",
                "TP. Hồ Chí Minh",
                true,
                Instant.now(),
                Instant.now()
        );
        String responseJson = objectMapper.writeValueAsString(response);
        assertThat(responseJson).contains("\"isDefault\":true");
        assertThat(responseJson).doesNotContain("\"default\":");
    }
}
