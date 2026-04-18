package com.cabins.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class UpdateCabinRequest {
    private String name;
    private String description;
    private String location;
    private BigDecimal pricePerNight;
    private Integer maxGuests;
}
