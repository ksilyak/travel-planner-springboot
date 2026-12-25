package com.example.travelplanner.controllers;

import com.example.travelplanner.domain.dto.EmailChangeRequestDto;
import com.example.travelplanner.domain.dto.UserDto;
import com.example.travelplanner.services.AuthService;
import com.example.travelplanner.services.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
public class UserController {
    private final UserService userService;
    private final AuthService authService;

    public UserController(UserService userService, AuthService authService) {
        this.userService = userService;
        this.authService = authService;
    }

    @PostMapping(path = "/users")
    public ResponseEntity<UserDto> createUser(@RequestBody UserDto userDto) {
        Optional<UserDto> savedUserDto = userService.save(userDto);
        return new ResponseEntity<>(savedUserDto.get(), HttpStatus.CREATED);
    }

    @GetMapping(path = "/users/{id}")
    public ResponseEntity<UserDto> getUser(@PathVariable("id") Long id) {
        Optional<UserDto> user = userService.findOne(id);
        if (user.isPresent()) {
            return new ResponseEntity<>(user.get(), HttpStatus.OK);
        }
        return new ResponseEntity<>(HttpStatus.NOT_FOUND);
    }

    @PutMapping(path = "/users/{id}")
    public ResponseEntity<UserDto> updateUser(@PathVariable("id") Long id, @RequestBody UserDto userDto) {
        Optional<UserDto> updatedUserDto = userService.update(id, userDto);
        return new ResponseEntity<>(updatedUserDto.get(), HttpStatus.OK);
    }

    @PostMapping(path = "/users/{id}/email-change")
    public ResponseEntity<Void> requestEmailChange(@PathVariable("id") Long id,
                                                   @Valid @RequestBody EmailChangeRequestDto request) {
        authService.requestEmailChange(id, request.getNewEmail());
        return ResponseEntity.accepted().build();
    }

    @DeleteMapping(path = "/users/{id}")
    public ResponseEntity<UserDto> deleteUser(@PathVariable("id") Long id) {
        if (userService.findOne(id).isPresent()) {
            userService.delete(id);
            return new ResponseEntity<>(HttpStatus.NO_CONTENT);
        } else {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
    }
}