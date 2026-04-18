package com.cabins.service;

import com.cabins.dto.*;
import com.cabins.entity.*;
import com.cabins.exception.BadRequestException;
import com.cabins.exception.ForbiddenException;
import com.cabins.exception.ResourceNotFoundException;
import com.cabins.repository.BookingRepository;
import com.cabins.repository.CabinRepository;
import com.cabins.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
@Transactional
public class BookingService {

    private final BookingRepository bookingRepository;
    private final CabinRepository cabinRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

    public Page<BookingResponse> getMyBookings(Pageable pageable) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return bookingRepository.findByUserId(user.getId(), pageable).map(this::toResponse);
    }

    public Page<BookingResponse> getAllBookings(Pageable pageable) {
        return bookingRepository.findAll(pageable).map(this::toResponse);
    }

    public BookingResponse getBookingById(Long id) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + id));

        User currentUser = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!booking.getUser().getUsername().equals(username) && !currentUser.getRole().name().equals("ADMIN")) {
            throw new ForbiddenException("You do not have access to this booking");
        }

        return toResponse(booking);
    }

    public BookingResponse createBooking(CreateBookingRequest request) {
        if (!request.getEndDate().isAfter(request.getStartDate())) {
            throw new BadRequestException("End date must be after start date");
        }

        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Cabin cabin = cabinRepository.findById(request.getCabinId())
                .orElseThrow(() -> new ResourceNotFoundException("Cabin not found with id: " + request.getCabinId()));

        if (request.getNumGuests() > cabin.getMaxGuests()) {
            throw new BadRequestException("Number of guests (" + request.getNumGuests() + ") exceeds cabin capacity (" + cabin.getMaxGuests() + ")");
        }

        if (!bookingRepository.findConflictingBookings(cabin.getId(), request.getStartDate(), request.getEndDate()).isEmpty()) {
            throw new BadRequestException("Cabin is not available for the selected dates");
        }

        long nights = ChronoUnit.DAYS.between(request.getStartDate(), request.getEndDate());
        BigDecimal totalPrice = cabin.getPricePerNight().multiply(BigDecimal.valueOf(nights));

        Booking booking = Booking.builder()
                .cabin(cabin)
                .user(user)
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .numGuests(request.getNumGuests())
                .totalPrice(totalPrice)
                .status(BookingStatus.CONFIRMED)
                .build();

        Booking saved = bookingRepository.save(booking);

        emailService.sendBookingConfirmation(
                user.getEmail(), user.getUsername(), cabin.getName(),
                request.getStartDate().toString(), request.getEndDate().toString(),
                totalPrice.toPlainString()
        );

        return toResponse(saved);
    }

    public BookingResponse updateBooking(Long id, UpdateBookingRequest request) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + id));

        if (!booking.getUser().getUsername().equals(username)) {
            throw new ForbiddenException("You can only update your own bookings");
        }
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BadRequestException("Cannot update a cancelled booking");
        }

        LocalDate newStart = request.getStartDate() != null ? request.getStartDate() : booking.getStartDate();
        LocalDate newEnd = request.getEndDate() != null ? request.getEndDate() : booking.getEndDate();

        if (!newEnd.isAfter(newStart)) {
            throw new BadRequestException("End date must be after start date");
        }

        if (request.getNumGuests() != null) {
            if (request.getNumGuests() > booking.getCabin().getMaxGuests()) {
                throw new BadRequestException("Number of guests exceeds cabin capacity");
            }
            booking.setNumGuests(request.getNumGuests());
        }

        if (request.getStartDate() != null || request.getEndDate() != null) {
            boolean hasConflict = bookingRepository.findConflictingBookings(
                    booking.getCabin().getId(), newStart, newEnd
            ).stream().anyMatch(b -> !b.getId().equals(id));
            if (hasConflict) {
                throw new BadRequestException("Cabin is not available for the selected dates");
            }
            booking.setStartDate(newStart);
            booking.setEndDate(newEnd);
            long nights = ChronoUnit.DAYS.between(newStart, newEnd);
            booking.setTotalPrice(booking.getCabin().getPricePerNight().multiply(BigDecimal.valueOf(nights)));
        }

        return toResponse(bookingRepository.save(booking));
    }

    public void cancelBooking(Long id) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + id));

        User currentUser = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!booking.getUser().getUsername().equals(username) && !currentUser.getRole().name().equals("ADMIN")) {
            throw new ForbiddenException("You can only cancel your own bookings");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        bookingRepository.save(booking);
    }

    private BookingResponse toResponse(Booking booking) {
        return BookingResponse.builder()
                .id(booking.getId())
                .cabinId(booking.getCabin().getId())
                .cabinName(booking.getCabin().getName())
                .userId(booking.getUser().getId())
                .username(booking.getUser().getUsername())
                .startDate(booking.getStartDate())
                .endDate(booking.getEndDate())
                .numGuests(booking.getNumGuests())
                .totalPrice(booking.getTotalPrice())
                .status(booking.getStatus().name())
                .createdAt(booking.getCreatedAt())
                .build();
    }
}
