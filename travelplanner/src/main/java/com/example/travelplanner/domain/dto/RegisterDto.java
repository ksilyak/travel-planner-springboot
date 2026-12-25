package com.example.travelplanner.domain.dto;

public record RegisterDto(
        String username,
        String email,
        String password
) {
}
