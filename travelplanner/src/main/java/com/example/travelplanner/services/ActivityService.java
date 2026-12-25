package com.example.travelplanner.services;

import com.example.travelplanner.domain.dto.ActivityDto;
import com.example.travelplanner.domain.entities.ActivityEntity;

import java.util.List;
import java.util.Optional;

public interface ActivityService {
    public Optional<ActivityDto> save(Long tripId, ActivityDto activityDto);

    public List<ActivityDto> findAll(Long tripId);

    public Optional<ActivityDto> findOne(Long id);

    public Optional<ActivityDto> update(Long id, ActivityDto activityDto);

    public void delete(Long id);
}
