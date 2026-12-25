package com.example.travelplanner.domain.dto;

import lombok.*;

import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RestaurantDto {
    private Long id;
    private String name;
    private String address;
    private LocalDate date;
    private LocalTime time;
    private Long tripId;
    private ExpenseDto expense;
}
