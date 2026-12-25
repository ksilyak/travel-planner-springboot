package com.example.travelplanner.domain.dto;

import jakarta.persistence.Column;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TripDto {
    private Long id;
    private String name;
    private String description;
    private LocalDate start_date;
    private LocalDate end_date;
    private UserDto user;
    private String profilePicture;
}
