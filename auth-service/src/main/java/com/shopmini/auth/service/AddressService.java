package com.shopmini.auth.service;

import com.shopmini.auth.dto.AddressRequest;
import com.shopmini.auth.dto.AddressResponse;
import com.shopmini.auth.entity.Address;
import com.shopmini.auth.repository.AddressRepository;
import com.shopmini.common.exception.AppException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AddressService {

    private final AddressRepository addressRepository;

    public AddressService(AddressRepository addressRepository) {
        this.addressRepository = addressRepository;
    }

    @Transactional(readOnly = true)
    public List<AddressResponse> listAddresses(Long userId) {
        return addressRepository.findByUserIdOrderByIsDefaultDescCreatedAtDesc(userId)
                .stream()
                .map(AddressResponse::from)
                .toList();
    }

    @Transactional
    public AddressResponse createAddress(Long userId, AddressRequest request) {
        boolean shouldBeDefault = request.isDefault() || !addressRepository.existsByUserId(userId);
        if (shouldBeDefault) {
            addressRepository.clearDefaultForUser(userId);
        }

        Address address = new Address();
        address.setUserId(userId);
        applyRequest(address, request, shouldBeDefault);

        return AddressResponse.from(addressRepository.save(address));
    }

    @Transactional
    public AddressResponse updateAddress(Long userId, Long addressId, AddressRequest request) {
        Address address = findOwnedAddress(userId, addressId);

        if (request.isDefault()) {
            addressRepository.clearOtherDefaultsForUser(userId, addressId);
        }

        applyRequest(address, request, request.isDefault());
        return AddressResponse.from(addressRepository.save(address));
    }

    @Transactional
    public void deleteAddress(Long userId, Long addressId) {
        Address address = findOwnedAddress(userId, addressId);
        addressRepository.delete(address);
    }

    private Address findOwnedAddress(Long userId, Long addressId) {
        Address address = addressRepository.findById(addressId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy địa chỉ giao hàng"));
        if (!address.getUserId().equals(userId)) {
            throw AppException.forbidden("Bạn không có quyền truy cập địa chỉ giao hàng này");
        }
        return address;
    }

    private void applyRequest(Address address, AddressRequest request, boolean isDefault) {
        address.setRecipientName(request.recipientName().trim());
        address.setPhone(request.phone().trim());
        address.setStreet(request.street().trim());
        address.setWard(request.ward() != null ? request.ward().trim() : null);
        address.setDistrict(request.district() != null ? request.district().trim() : null);
        address.setCity(request.city().trim());
        address.setDefault(isDefault);
    }
}
