package com.example.travelplanner.repositories;

import com.example.travelplanner.domain.entities.ActivityEntity;
import com.example.travelplanner.domain.entities.TripEntity;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ActivityRepository extends CrudRepository<ActivityEntity,Long> {
    List<ActivityEntity> findAllByTrip(TripEntity trip);

    void flush();
}
