package com.example.travelplanner.services;

import com.example.travelplanner.domain.dto.RestaurantDto;

import java.util.List;
import java.util.Optional;

public interface RestaurantService {
    public Optional<RestaurantDto> save(long tripId, RestaurantDto dto);

    public List<RestaurantDto> findAll(long tripId);

    public Optional<RestaurantDto> findOne(long id);

    public Optional<RestaurantDto> update(long id, RestaurantDto dto);

    public void delete(Long id);
}
