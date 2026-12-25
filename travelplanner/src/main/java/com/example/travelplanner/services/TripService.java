package com.example.travelplanner.services;

import com.example.travelplanner.domain.dto.TripDto;

import java.util.List;
import java.util.Optional;

public interface TripService {
    public Optional<TripDto> save(TripDto tripDto);

    public List<TripDto> findAll(Long userId);

    public Optional<TripDto> findOne(Long id);

    public Optional<TripDto> update(Long id, TripDto tripDto);

    public void delete(Long id);
    public List<TripDto> findAll();
}
