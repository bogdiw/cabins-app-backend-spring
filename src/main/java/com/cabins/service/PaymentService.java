package com.cabins.service;

import com.cabins.dto.*;
import com.cabins.entity.*;
import com.cabins.exception.BadRequestException;
import com.cabins.exception.ConflictException;
import com.cabins.exception.ForbiddenException;
import com.cabins.exception.ResourceNotFoundException;
import com.cabins.repository.BookingRepository;
import com.cabins.repository.PaymentRepository;
import com.cabins.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Transactional
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;

    public PaymentResponse createPayment(CreatePaymentRequest request) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        Booking booking = bookingRepository.findById(request.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + request.getBookingId()));

        if (!booking.getUser().getUsername().equals(username)) {
            throw new ForbiddenException("You can only pay for your own bookings");
        }

        if (paymentRepository.findByBookingId(request.getBookingId()).isPresent()) {
            throw new ConflictException("Payment already exists for this booking");
        }

        PaymentMethod paymentMethod;
        try {
            paymentMethod = PaymentMethod.valueOf(request.getPaymentMethod().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid payment method: " + request.getPaymentMethod());
        }

        Payment payment = Payment.builder()
                .booking(booking)
                .amount(booking.getTotalPrice())
                .paymentDate(LocalDateTime.now())
                .paymentMethod(paymentMethod)
                .status(PaymentStatus.COMPLETED)
                .build();

        return toResponse(paymentRepository.save(payment));
    }

    public PaymentResponse getPaymentByBookingId(Long bookingId) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + bookingId));

        User currentUser = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!booking.getUser().getUsername().equals(username) && !currentUser.getRole().name().equals("ADMIN")) {
            throw new ForbiddenException("You do not have access to this payment");
        }

        Payment payment = paymentRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found for booking: " + bookingId));

        return toResponse(payment);
    }

    public PaymentResponse getPaymentById(Long id) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with id: " + id));

        User currentUser = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!payment.getBooking().getUser().getUsername().equals(username) && !currentUser.getRole().name().equals("ADMIN")) {
            throw new ForbiddenException("You do not have access to this payment");
        }

        return toResponse(payment);
    }

    public PaymentResponse refundPayment(Long id) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with id: " + id));

        User currentUser = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!payment.getBooking().getUser().getUsername().equals(username) && !currentUser.getRole().name().equals("ADMIN")) {
            throw new ForbiddenException("You do not have permission to refund this payment");
        }

        if (payment.getStatus() != PaymentStatus.COMPLETED) {
            throw new BadRequestException("Only completed payments can be refunded");
        }

        payment.setStatus(PaymentStatus.REFUNDED);
        return toResponse(paymentRepository.save(payment));
    }

    private PaymentResponse toResponse(Payment payment) {
        return PaymentResponse.builder()
                .id(payment.getId())
                .bookingId(payment.getBooking().getId())
                .amount(payment.getAmount())
                .paymentDate(payment.getPaymentDate())
                .paymentMethod(payment.getPaymentMethod().name())
                .status(payment.getStatus().name())
                .build();
    }
}
