package com.example.travelplanner.repositories;

import com.example.travelplanner.domain.entities.ExpenseEntity;
import com.example.travelplanner.domain.entities.TripEntity;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;
@Repository
public interface ExpensesRepository extends CrudRepository<ExpenseEntity,Long> {
    List<ExpenseEntity> findAllByTrip(TripEntity trip);

    void flush();
}
