package com.cabins.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingResponse {
    private Long id;
    private Long cabinId;
    private String cabinName;
    private Long userId;
    private String username;
    private LocalDate startDate;
    private LocalDate endDate;
    private int numGuests;
    private BigDecimal totalPrice;
    private String status;
    private LocalDateTime createdAt;
}
