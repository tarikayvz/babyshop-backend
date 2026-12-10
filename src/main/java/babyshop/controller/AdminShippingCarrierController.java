package babyshop.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import babyshop.dto.shipping.ShippingCarrierRequest;
import babyshop.dto.shipping.ShippingCarrierResponse;

import babyshop.service.ShippingCarrierService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/shipping/carriers")
@RequiredArgsConstructor
public class AdminShippingCarrierController {

    private final ShippingCarrierService carrierService;

    @PostMapping
    public ResponseEntity<ShippingCarrierResponse> create(

            @Valid
            @RequestBody
            ShippingCarrierRequest request
    ) {

        return ResponseEntity

                .status(HttpStatus.CREATED)

                .body(carrierService.create(request));
    }

    @GetMapping
    public List<ShippingCarrierResponse> getAll() {

        return carrierService.getAll();
    }

    @GetMapping("/{carrierId}")
    public ShippingCarrierResponse getById(

            @PathVariable Long carrierId
    ) {

        return carrierService.getById(carrierId);
    }

    @PutMapping("/{carrierId}")
    public ShippingCarrierResponse update(

            @PathVariable Long carrierId,

            @Valid
            @RequestBody
            ShippingCarrierRequest request
    ) {

        return carrierService.update(carrierId, request);
    }

    @PatchMapping("/{carrierId}/activate")
    public ShippingCarrierResponse activate(

            @PathVariable Long carrierId
    ) {

        return carrierService.changeStatus(carrierId, true);
    }

    @PatchMapping("/{carrierId}/deactivate")
    public ShippingCarrierResponse deactivate(

            @PathVariable Long carrierId
    ) {

        return carrierService.changeStatus(carrierId, false);
    }
}