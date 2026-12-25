package com.example.travelplanner.domain.dto;

import com.example.travelplanner.domain.enums.Currency;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserDto {
    private Long id;
    private String username;
    private String email;
    private String password;
    private String bio;
    private String profilePicture;
    private Currency preferredCurrency;
    private String pendingEmail;
}