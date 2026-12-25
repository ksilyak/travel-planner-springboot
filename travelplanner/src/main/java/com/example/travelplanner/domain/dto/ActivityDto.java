package com.example.travelplanner.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ActivityDto {
    private Long id;
    private String name;
    private String description;
    private LocalDate date;
    private LocalTime time;
    private String location;
    private Long tripId;
    private ExpenseDto expense;
}