package babyshop.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.address.AddressRequest;
import babyshop.dto.address.AddressResponse;

import babyshop.entity.User;
import babyshop.entity.UserAddress;

import babyshop.enums.UserRole;

import babyshop.exception.ApiException;

import babyshop.mapper.UserAddressMapper;

import babyshop.repository.UserRepository;
import babyshop.repository.UserAddressRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserAddressService {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final int MAX_ADDRESSES = 10;

    private static final String COUNTRY_CODE = "TR";

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final UserRepository userRepository;

    private final UserAddressRepository addressRepository;

    private final UserAddressMapper addressMapper;

    // ==========================================
    // GET ALL ADDRESSES
    // ==========================================

    @Transactional(readOnly = true)
    public List<AddressResponse> getAddresses(Long userId) {

        findActiveCustomer(userId);

        return addressRepository

                .findByUserIdOrderByCreatedAtDescIdDesc(userId)

                .stream()

                .map(addressMapper::toResponse)

                .toList();
    }

    // ==========================================
    // GET ADDRESS BY ID
    // ==========================================

    @Transactional(readOnly = true)
    public AddressResponse getAddress(

            Long userId,

            Long addressId) {

        findActiveCustomer(userId);

        UserAddress address = findOwnedAddress(

                userId,

                addressId
        );

        return addressMapper.toResponse(address);
    }

    // ==========================================
    // CREATE ADDRESS
    // ==========================================

    @Transactional
    public AddressResponse createAddress(

            Long userId,

            AddressRequest request) {

        User user = lockActiveCustomer(userId);

        long addressCount = addressRepository

                .countByUserId(userId);

        if (addressCount >= MAX_ADDRESSES) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "ADDRESS_LIMIT_EXCEEDED",

                "En fazla 10 adres kaydedebilirsiniz."
            );
        }

        UserAddress address = new UserAddress();

        address.setUser(user);

        applyRequest(address, request);

        boolean defaultShipping =

                addressCount == 0

                || Boolean.TRUE.equals(
                    request.defaultShipping()
                )

                || addressRepository
                    .findByUserIdAndDefaultShippingTrue(userId)
                    .isEmpty();

        boolean defaultBilling =

                addressCount == 0

                || Boolean.TRUE.equals(
                    request.defaultBilling()
                )

                || addressRepository
                    .findByUserIdAndDefaultBillingTrue(userId)
                    .isEmpty();

        if (defaultShipping) {

            clearDefaultShipping(userId, null);
        }

        if (defaultBilling) {

            clearDefaultBilling(userId, null);
        }

        address.setDefaultShipping(defaultShipping);

        address.setDefaultBilling(defaultBilling);

        UserAddress savedAddress = addressRepository

                .saveAndFlush(address);

        return addressMapper.toResponse(savedAddress);
    }

    // ==========================================
    // UPDATE ADDRESS
    // ==========================================

    @Transactional
    public AddressResponse updateAddress(

            Long userId,

            Long addressId,

            AddressRequest request) {

        lockActiveCustomer(userId);

        UserAddress address = findOwnedAddress(

                userId,

                addressId
        );

        applyRequest(address, request);

        if (Boolean.TRUE.equals(
                request.defaultShipping())) {

            clearDefaultShipping(userId, addressId);

            address.setDefaultShipping(true);
        }

        if (Boolean.TRUE.equals(
                request.defaultBilling())) {

            clearDefaultBilling(userId, addressId);

            address.setDefaultBilling(true);
        }

        UserAddress savedAddress = addressRepository

                .saveAndFlush(address);

        return addressMapper.toResponse(savedAddress);
    }

    // ==========================================
    // SET DEFAULT SHIPPING ADDRESS
    // ==========================================

    @Transactional
    public AddressResponse setDefaultShipping(

            Long userId,

            Long addressId) {

        lockActiveCustomer(userId);

        UserAddress address = findOwnedAddress(

                userId,

                addressId
        );

        if (address.isDefaultShipping()) {

            return addressMapper.toResponse(address);
        }

        clearDefaultShipping(userId, addressId);

        address.setDefaultShipping(true);

        UserAddress savedAddress = addressRepository

                .saveAndFlush(address);

        return addressMapper.toResponse(savedAddress);
    }

    // ==========================================
    // SET DEFAULT BILLING ADDRESS
    // ==========================================

    @Transactional
    public AddressResponse setDefaultBilling(

            Long userId,

            Long addressId) {

        lockActiveCustomer(userId);

        UserAddress address = findOwnedAddress(

                userId,

                addressId
        );

        if (address.isDefaultBilling()) {

            return addressMapper.toResponse(address);
        }

        clearDefaultBilling(userId, addressId);

        address.setDefaultBilling(true);

        UserAddress savedAddress = addressRepository

                .saveAndFlush(address);

        return addressMapper.toResponse(savedAddress);
    }

    // ==========================================
    // DELETE ADDRESS
    // ==========================================

    @Transactional
    public void deleteAddress(

            Long userId,

            Long addressId) {

        lockActiveCustomer(userId);

        UserAddress address = findOwnedAddress(

                userId,

                addressId
        );

        boolean wasDefaultShipping =

                address.isDefaultShipping();

        boolean wasDefaultBilling =

                address.isDefaultBilling();

        addressRepository.delete(address);

        addressRepository.flush();

        // FIND REPLACEMENT ADDRESS

        if (wasDefaultShipping || wasDefaultBilling) {

            addressRepository

                .findFirstByUserIdAndIdNotOrderByCreatedAtDescIdDesc(

                    userId,

                    addressId
                )

                .ifPresent(replacement -> {

                    if (wasDefaultShipping) {

                        replacement.setDefaultShipping(true);
                    }

                    if (wasDefaultBilling) {

                        replacement.setDefaultBilling(true);
                    }

                    addressRepository.saveAndFlush(replacement);
                });
        }
    }

    // ==========================================
    // CLEAR PREVIOUS DEFAULT SHIPPING
    // ==========================================

    private void clearDefaultShipping(

            Long userId,

            Long excludedAddressId) {

        addressRepository

            .findByUserIdAndDefaultShippingTrue(userId)

            .filter(address ->

                !address.getId().equals(excludedAddressId)
            )

            .ifPresent(address -> {

                address.setDefaultShipping(false);

                addressRepository.saveAndFlush(address);
            });
    }

    // ==========================================
    // CLEAR PREVIOUS DEFAULT BILLING
    // ==========================================

    private void clearDefaultBilling(

            Long userId,

            Long excludedAddressId) {

        addressRepository

            .findByUserIdAndDefaultBillingTrue(userId)

            .filter(address ->

                !address.getId().equals(excludedAddressId)
            )

            .ifPresent(address -> {

                address.setDefaultBilling(false);

                addressRepository.saveAndFlush(address);
            });
    }

    // ==========================================
    // FIND OWNED ADDRESS
    // ==========================================

    private UserAddress findOwnedAddress(

            Long userId,

            Long addressId) {

        return addressRepository

                .findByIdAndUserId(addressId, userId)

                .orElseThrow(() -> new ApiException(

                    HttpStatus.NOT_FOUND,

                    "ADDRESS_NOT_FOUND",

                    "Adres bulunamadı."
                ));
    }

    // ==========================================
    // FIND ACTIVE CUSTOMER
    // ==========================================

    private User findActiveCustomer(Long userId) {

        User user = userRepository

                .findById(userId)

                .orElseThrow(() -> new ApiException(

                    HttpStatus.NOT_FOUND,

                    "USER_NOT_FOUND",

                    "Kullanıcı bulunamadı."
                ));

        validateCustomer(user);

        return user;
    }

    // ==========================================
    // LOCK ACTIVE CUSTOMER
    // ==========================================

    private User lockActiveCustomer(Long userId) {

        User user = userRepository

                .findByIdForUpdate(userId)

                .orElseThrow(() -> new ApiException(

                    HttpStatus.NOT_FOUND,

                    "USER_NOT_FOUND",

                    "Kullanıcı bulunamadı."
                ));

        validateCustomer(user);

        return user;
    }

    // ==========================================
    // VALIDATE CUSTOMER
    // ==========================================

    private void validateCustomer(User user) {

        if (!user.isActive()) {

            throw new ApiException(

                HttpStatus.FORBIDDEN,

                "ACCOUNT_DISABLED",

                "Kullanıcı hesabı aktif değil."
            );
        }

        if (user.getRole() != UserRole.CUSTOMER) {

            throw new ApiException(

                HttpStatus.FORBIDDEN,

                "CUSTOMER_ROLE_REQUIRED",

                "Bu işlem yalnızca müşteriler tarafından yapılabilir."
            );
        }
    }

    // ==========================================
    // APPLY REQUEST
    // ==========================================

    private void applyRequest(

            UserAddress address,

            AddressRequest request) {

        address.setTitle(request.title().trim());

        address.setFirstName(request.firstName().trim());

        address.setLastName(request.lastName().trim());

        address.setPhone(normalizePhone(request.phone()));

        address.setCountryCode(COUNTRY_CODE);

        address.setCity(request.city().trim());

        address.setDistrict(request.district().trim());

        address.setNeighborhood(

            normalizeOptional(request.neighborhood())
        );

        address.setAddressLine(

            request.addressLine().trim()
        );

        address.setPostalCode(

            normalizeOptional(request.postalCode())
        );
    }

    // ==========================================
    // NORMALIZE OPTIONAL TEXT
    // ==========================================

    private String normalizeOptional(String value) {

        if (value == null || value.isBlank()) {

            return null;
        }

        return value.trim();
    }

    // ==========================================
    // NORMALIZE PHONE NUMBER
    // ==========================================

    private String normalizePhone(String phone) {

        String normalized = phone.trim();

        if (normalized.startsWith("+90")) {

            return normalized;
        }

        if (normalized.startsWith("0")) {

            return "+90" + normalized.substring(1);
        }

        return "+90" + normalized;
    }
}