package com.example.travelplanner.domain.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExpenseDto {
    private Long id;
    private String description;
    private BigDecimal amount;
    private String currency;
    private LocalDate date;
    private LocalDate date2;
    private String category;

    @JsonIgnore
    private TripDto trip;

    @JsonIgnore
    private ActivityDto activity;

    @JsonIgnore
    private RestaurantDto restaurant;

    @JsonIgnore
    private TransportDto transport;
}