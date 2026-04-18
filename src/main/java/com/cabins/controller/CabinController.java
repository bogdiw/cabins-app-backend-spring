package com.cabins.controller;

import com.cabins.dto.*;
import com.cabins.service.CabinService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cabins")
@RequiredArgsConstructor
@Tag(name = "Cabins")
public class CabinController {

    private final CabinService cabinService;

    @GetMapping
    @Operation(summary = "Get all cabins (with search and pagination)")
    public ResponseEntity<PagedResponse<CabinResponse>> getAllCabins(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String query) {
        var result = cabinService.getAllCabins(PageRequest.of(page, size), query);
        return ResponseEntity.ok(new PagedResponse<>(result.getContent(), result.getNumber(),
                result.getSize(), result.getTotalElements(), result.getTotalPages()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get cabin by ID")
    public ResponseEntity<CabinResponse> getCabinById(@PathVariable Long id) {
        return ResponseEntity.ok(cabinService.getCabinById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('HOST', 'ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Create a cabin")
    public ResponseEntity<CabinResponse> createCabin(@Valid @RequestBody CreateCabinRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cabinService.createCabin(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Update a cabin")
    public ResponseEntity<CabinResponse> updateCabin(@PathVariable Long id,
                                                      @RequestBody UpdateCabinRequest request) {
        return ResponseEntity.ok(cabinService.updateCabin(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Delete a cabin")
    public ResponseEntity<Void> deleteCabin(@PathVariable Long id) {
        cabinService.deleteCabin(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/my")
    @PreAuthorize("isAuthenticated()")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Get my cabins")
    public ResponseEntity<List<CabinResponse>> getMyCabins() {
        return ResponseEntity.ok(cabinService.getMyCabins());
    }
}
