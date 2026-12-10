package babyshop.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.address.AddressRequest;
import babyshop.dto.address.AddressResponse;

import babyshop.exception.ApiException;

import babyshop.service.UserAddressService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/customer/addresses")
@RequiredArgsConstructor
public class UserAddressController {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final UserAddressService addressService;

    // ==========================================
    // GET ALL ADDRESSES
    // ==========================================

    @GetMapping
    public ResponseEntity<List<AddressResponse>>
            getAddresses(

                @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(

            addressService.getAddresses(getUserId(jwt))
        );
    }

    // ==========================================
    // GET ADDRESS BY ID
    // ==========================================

    @GetMapping("/{addressId}")
    public ResponseEntity<AddressResponse> getAddress(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long addressId) {

        return ResponseEntity.ok(

            addressService.getAddress(

                getUserId(jwt),

                addressId
            )
        );
    }

    // ==========================================
    // CREATE ADDRESS
    // ==========================================

    @PostMapping
    public ResponseEntity<AddressResponse> createAddress(

            @AuthenticationPrincipal Jwt jwt,

            @Valid @RequestBody AddressRequest request) {

        AddressResponse response =

                addressService.createAddress(

                    getUserId(jwt),

                    request
                );

        return ResponseEntity

                .status(HttpStatus.CREATED)

                .body(response);
    }

    // ==========================================
    // UPDATE ADDRESS
    // ==========================================

    @PutMapping("/{addressId}")
    public ResponseEntity<AddressResponse> updateAddress(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long addressId,

            @Valid @RequestBody AddressRequest request) {

        return ResponseEntity.ok(

            addressService.updateAddress(

                getUserId(jwt),

                addressId,

                request
            )
        );
    }

    // ==========================================
    // SET DEFAULT SHIPPING ADDRESS
    // ==========================================

    @PatchMapping("/{addressId}/default-shipping")
    public ResponseEntity<AddressResponse>
            setDefaultShipping(

                @AuthenticationPrincipal Jwt jwt,

                @PathVariable Long addressId) {

        return ResponseEntity.ok(

            addressService.setDefaultShipping(

                getUserId(jwt),

                addressId
            )
        );
    }

    // ==========================================
    // SET DEFAULT BILLING ADDRESS
    // ==========================================

    @PatchMapping("/{addressId}/default-billing")
    public ResponseEntity<AddressResponse>
            setDefaultBilling(

                @AuthenticationPrincipal Jwt jwt,

                @PathVariable Long addressId) {

        return ResponseEntity.ok(

            addressService.setDefaultBilling(

                getUserId(jwt),

                addressId
            )
        );
    }

    // ==========================================
    // DELETE ADDRESS
    // ==========================================

    @DeleteMapping("/{addressId}")
    public ResponseEntity<Void> deleteAddress(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long addressId) {

        addressService.deleteAddress(

            getUserId(jwt),

            addressId
        );

        return ResponseEntity.noContent().build();
    }

    // ==========================================
    // GET AUTHENTICATED USER ID
    // ==========================================

    private Long getUserId(Jwt jwt) {

        if (jwt == null) {

            throw new ApiException(

                HttpStatus.UNAUTHORIZED,

                "UNAUTHORIZED",

                "Kimlik doğrulaması gerekli."
            );
        }

        try {

            Long userId = Long.valueOf(jwt.getSubject());

            if (userId <= 0) {

                throw new NumberFormatException();
            }

            return userId;

        } catch (NumberFormatException exception) {

            throw new ApiException(

                HttpStatus.UNAUTHORIZED,

                "INVALID_AUTHENTICATED_USER",

                "Geçersiz kullanıcı bilgisi."
            );
        }
    }
}