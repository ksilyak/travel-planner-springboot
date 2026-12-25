package com.example.travelplanner.services;

import com.example.travelplanner.domain.dto.UserDto;

import java.util.Optional;

public interface UserService {
    public Optional<UserDto> findOne(Long id);

    public Optional<UserDto> save(UserDto userDto);

    public Optional<UserDto> update(Long id, UserDto userDto);

    public void delete(Long id);
}
