package com.example.travelplanner.domain.dto;

public record JwtDto(
        String accessToken,
        Long userId,
        String email
) {
}
