package com.tomato.rider;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/riders")
public class RiderLocationController {

    private final RiderLocationService riderLocationService;

    public RiderLocationController(RiderLocationService riderLocationService) {
        this.riderLocationService = riderLocationService;
    }

    @PostMapping("/{id}/location")
    public Rider updateLocation(
            @PathVariable Long id,
            @Valid @RequestBody UpdateLocationRequest request) {

        return riderLocationService.updateLocation(id, request);
    }
}
