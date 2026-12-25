package com.example.travelplanner.services.impl;

import com.example.travelplanner.domain.dto.UserDto;
import com.example.travelplanner.domain.entities.UserEntity;
import com.example.travelplanner.mappers.Mapper;
import com.example.travelplanner.repositories.UserRepository;
import com.example.travelplanner.services.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

@Service
public class UserServiceImpl implements UserService {
    private final UserRepository userRepository;
    private final Mapper<UserEntity, UserDto> userMapper;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(UserRepository userRepository,
                           Mapper<UserEntity, UserDto> userMapper,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public Optional<UserDto> findOne(Long id) {
        Optional<UserEntity> userEntity = userRepository.findById(id);
        return userEntity.map(userMapper::mapTo);
    }

    @Override
    public Optional<UserDto> save(UserDto userDto) {
        UserEntity userEntity = userMapper.mapFrom(userDto);
        if (userEntity.getPassword() != null && !userEntity.getPassword().isBlank()) {
            userEntity.setPassword(passwordEncoder.encode(userEntity.getPassword()));
        }
        UserEntity savedUserEntity = userRepository.save(userEntity);
        return Optional.of(userMapper.mapTo(savedUserEntity));
    }

    @Override
    public Optional<UserDto> update(Long id, UserDto userDto) {
        Optional<UserEntity> foundUserEntity = userRepository.findById(id);
        if (foundUserEntity.isEmpty()) {
            return Optional.empty();
        }

        UserEntity foundUser = foundUserEntity.get();

        if (userDto.getUsername() != null && !userDto.getUsername().isBlank()
                && !userDto.getUsername().equals(foundUser.getUsername())) {
            if (userRepository.findByUsername(userDto.getUsername()).isPresent()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already taken.");
            }
            foundUser.setUsername(userDto.getUsername());
        }

        if (userDto.getPassword() != null && !userDto.getPassword().isBlank()) {
            foundUser.setPassword(passwordEncoder.encode(userDto.getPassword()));
        }
        if (userDto.getBio() != null) {
            foundUser.setBio(userDto.getBio());
        }
        if (userDto.getProfilePicture() != null) {
            foundUser.setProfilePicture(userDto.getProfilePicture());
        }
        if (userDto.getPreferredCurrency() != null) {
            foundUser.setPreferredCurrency(userDto.getPreferredCurrency());
        }

        UserEntity savedUserEntity = userRepository.save(foundUser);
        return Optional.of(userMapper.mapTo(savedUserEntity));
    }

    @Override
    public void delete(Long id) {
        userRepository.deleteById(id);
    }
}