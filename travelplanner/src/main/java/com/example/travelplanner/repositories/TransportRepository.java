package com.example.travelplanner.repositories;

import com.example.travelplanner.domain.entities.TransportEntity;
import com.example.travelplanner.domain.entities.TripEntity;
import org.springframework.data.repository.CrudRepository;
import java.util.List;
import java.util.Optional;

public interface TransportRepository extends CrudRepository<TransportEntity,Long> {
    List<TransportEntity> findAllByTrip(TripEntity trip);

    void flush();
}
