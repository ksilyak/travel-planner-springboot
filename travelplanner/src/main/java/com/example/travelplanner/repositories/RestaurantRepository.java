package com.example.travelplanner.repositories;

import com.example.travelplanner.domain.dto.RestaurantDto;
import com.example.travelplanner.domain.entities.RestaurantEntity;
import com.example.travelplanner.domain.entities.TransportEntity;
import com.example.travelplanner.domain.entities.TripEntity;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;
@Repository
public interface RestaurantRepository extends CrudRepository<RestaurantEntity, Long> {
    List<RestaurantEntity> findAllByTrip(TripEntity trip);

    void flush();
}
