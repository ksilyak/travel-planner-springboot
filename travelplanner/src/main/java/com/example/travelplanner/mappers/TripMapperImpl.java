package com.example.travelplanner.mappers;

import com.example.travelplanner.domain.dto.TripDto;
import com.example.travelplanner.domain.dto.UserDto;
import com.example.travelplanner.domain.entities.TripEntity;
import com.example.travelplanner.domain.entities.UserEntity;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Component;

@Component
public class TripMapperImpl implements Mapper<TripEntity, TripDto> {
    private ModelMapper modelMapper;

    public TripMapperImpl(ModelMapper modelMapper) {
        this.modelMapper = modelMapper;
    }

    @Override
    public TripDto mapTo(TripEntity tripEntity) {

        return modelMapper.map(tripEntity, TripDto.class);
    }

    @Override
    public TripEntity mapFrom(TripDto tripDto) {

        return modelMapper.map(tripDto, TripEntity.class);
    }
}