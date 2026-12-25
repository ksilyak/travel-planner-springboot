package com.example.travelplanner.repositories;

import com.example.travelplanner.domain.entities.TripEntity;
import com.example.travelplanner.domain.entities.UserEntity;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;
@Repository
public interface TripRepository extends CrudRepository<TripEntity, Long> {

    List<TripEntity> findAllByUser(UserEntity user);
}
