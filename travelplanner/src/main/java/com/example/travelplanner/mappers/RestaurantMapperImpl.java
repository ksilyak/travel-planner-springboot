package com.example.travelplanner.mappers;

import com.example.travelplanner.domain.dto.RestaurantDto;
import com.example.travelplanner.domain.entities.RestaurantEntity;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Component;

@Component
public class RestaurantMapperImpl implements Mapper<RestaurantEntity, RestaurantDto> {

    private final ModelMapper modelMapper;

    public RestaurantMapperImpl(ModelMapper modelMapper) {
        this.modelMapper = modelMapper;
    }

    @Override
    public RestaurantDto mapTo(RestaurantEntity restaurantEntity) {
        if (restaurantEntity == null) return null;
        RestaurantDto dto = modelMapper.map(restaurantEntity, RestaurantDto.class);
        if (restaurantEntity.getTrip() != null) {
            dto.setTripId(restaurantEntity.getTrip().getId());
        }
        return dto;
    }

    @Override
    public RestaurantEntity mapFrom(RestaurantDto restaurantDto) {
        if (restaurantDto == null) return null;
        RestaurantEntity entity = new RestaurantEntity();
        entity.setId(restaurantDto.getId());
        entity.setName(restaurantDto.getName());
        entity.setAddress(restaurantDto.getAddress());
        entity.setDate(restaurantDto.getDate());
        entity.setTime(restaurantDto.getTime());
        return entity;
    }
}