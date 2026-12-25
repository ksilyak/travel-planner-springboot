package com.example.travelplanner.mappers;

import com.example.travelplanner.domain.dto.ActivityDto;
import com.example.travelplanner.domain.entities.ActivityEntity;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Component;

@Component
public class ActivityMapperImpl implements Mapper<ActivityEntity, ActivityDto> {

    private final ModelMapper modelMapper;

    public ActivityMapperImpl(ModelMapper modelMapper) {
        this.modelMapper = modelMapper;
    }

    @Override
    public ActivityDto mapTo(ActivityEntity activityEntity) {
        if (activityEntity == null) return null;
        ActivityDto dto = modelMapper.map(activityEntity, ActivityDto.class);
        if (activityEntity.getTrip() != null) {
            dto.setTripId(activityEntity.getTrip().getId());
        }
        return dto;
    }

    @Override
    public ActivityEntity mapFrom(ActivityDto activityDto) {
        if (activityDto == null) return null;
        ActivityEntity entity = new ActivityEntity();
        entity.setId(activityDto.getId());
        entity.setName(activityDto.getName());
        entity.setDescription(activityDto.getDescription());
        entity.setDate(activityDto.getDate());
        entity.setTime(activityDto.getTime());
        entity.setLocation(activityDto.getLocation());
        return entity;
    }
}