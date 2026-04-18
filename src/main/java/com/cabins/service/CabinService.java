package com.cabins.service;

import com.cabins.dto.*;
import com.cabins.entity.Cabin;
import com.cabins.entity.User;
import com.cabins.exception.ForbiddenException;
import com.cabins.exception.ResourceNotFoundException;
import com.cabins.repository.CabinRepository;
import com.cabins.repository.ReviewRepository;
import com.cabins.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class CabinService {

    private final CabinRepository cabinRepository;
    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;

    public Page<CabinResponse> getAllCabins(Pageable pageable, String query) {
        Page<Cabin> cabins = (query != null && !query.isBlank())
                ? cabinRepository.searchCabins(query, pageable)
                : cabinRepository.findAllByOrderByCreatedAtDesc(pageable);
        return cabins.map(this::toResponse);
    }

    public CabinResponse getCabinById(Long id) {
        Cabin cabin = cabinRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cabin not found with id: " + id));
        return toResponse(cabin);
    }

    public CabinResponse createCabin(CreateCabinRequest request) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User owner = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Cabin cabin = Cabin.builder()
                .name(request.getName())
                .description(request.getDescription())
                .location(request.getLocation())
                .pricePerNight(request.getPricePerNight())
                .maxGuests(request.getMaxGuests())
                .owner(owner)
                .build();

        return toResponse(cabinRepository.save(cabin));
    }

    public CabinResponse updateCabin(Long id, UpdateCabinRequest request) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        Cabin cabin = cabinRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cabin not found with id: " + id));

        if (!cabin.getOwner().getUsername().equals(username)) {
            User currentUser = userRepository.findByUsername(username)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));
            if (!currentUser.getRole().name().equals("ADMIN")) {
                throw new ForbiddenException("You can only update your own cabins");
            }
        }

        if (request.getName() != null) cabin.setName(request.getName());
        if (request.getDescription() != null) cabin.setDescription(request.getDescription());
        if (request.getLocation() != null) cabin.setLocation(request.getLocation());
        if (request.getPricePerNight() != null) cabin.setPricePerNight(request.getPricePerNight());
        if (request.getMaxGuests() != null) cabin.setMaxGuests(request.getMaxGuests());

        return toResponse(cabinRepository.save(cabin));
    }

    public void deleteCabin(Long id) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        Cabin cabin = cabinRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cabin not found with id: " + id));

        if (!cabin.getOwner().getUsername().equals(username)) {
            User currentUser = userRepository.findByUsername(username)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));
            if (!currentUser.getRole().name().equals("ADMIN")) {
                throw new ForbiddenException("You can only delete your own cabins");
            }
        }

        cabinRepository.delete(cabin);
    }

    public List<CabinResponse> getMyCabins() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return cabinRepository.findByOwnerId(user.getId()).stream()
                .map(this::toResponse).toList();
    }

    private CabinResponse toResponse(Cabin cabin) {
        Double avg = reviewRepository.getAverageRatingForCabin(cabin.getId());
        return CabinResponse.builder()
                .id(cabin.getId())
                .name(cabin.getName())
                .description(cabin.getDescription())
                .location(cabin.getLocation())
                .pricePerNight(cabin.getPricePerNight())
                .maxGuests(cabin.getMaxGuests())
                .ownerUsername(cabin.getOwner().getUsername())
                .averageRating(avg)
                .createdAt(cabin.getCreatedAt())
                .build();
    }
}
