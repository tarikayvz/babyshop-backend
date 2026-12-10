package babyshop.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import babyshop.dto.shipping.ShippingMethodRequest;
import babyshop.dto.shipping.ShippingMethodResponse;

import babyshop.service.ShippingMethodService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/shipping/methods")
@RequiredArgsConstructor
public class AdminShippingMethodController {

    private final ShippingMethodService methodService;

    @PostMapping
    public ResponseEntity<ShippingMethodResponse> create(

            @Valid
            @RequestBody
            ShippingMethodRequest request
    ) {

        return ResponseEntity

                .status(HttpStatus.CREATED)

                .body(methodService.create(request));
    }

    @GetMapping
    public List<ShippingMethodResponse> getAll(

            @RequestParam(required = false)
            Long carrierId
    ) {

        return methodService.getAll(carrierId);
    }

    @GetMapping("/{methodId}")
    public ShippingMethodResponse getById(

            @PathVariable Long methodId
    ) {

        return methodService.getById(methodId);
    }

    @PutMapping("/{methodId}")
    public ShippingMethodResponse update(

            @PathVariable Long methodId,

            @Valid
            @RequestBody
            ShippingMethodRequest request
    ) {

        return methodService.update(methodId, request);
    }

    @PatchMapping("/{methodId}/activate")
    public ShippingMethodResponse activate(

            @PathVariable Long methodId
    ) {

        return methodService.changeStatus(methodId, true);
    }

    @PatchMapping("/{methodId}/deactivate")
    public ShippingMethodResponse deactivate(

            @PathVariable Long methodId
    ) {

        return methodService.changeStatus(methodId, false);
    }

    @PatchMapping("/{methodId}/default")
    public ShippingMethodResponse setDefault(

            @PathVariable Long methodId
    ) {

        return methodService.setDefault(methodId);
    }
}