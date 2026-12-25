package com.example.travelplanner.mappers;

import com.example.travelplanner.domain.dto.TransportDto;
import com.example.travelplanner.domain.entities.TransportEntity;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Component;
@Component
public class TransportMapperImpl implements Mapper<TransportEntity, TransportDto> {

    private final ModelMapper modelMapper;

    public TransportMapperImpl(ModelMapper modelMapper) {
        this.modelMapper = modelMapper;
    }

    @Override
    public TransportDto mapTo(TransportEntity transportEntity) {
        if (transportEntity == null) return null;
        TransportDto dto = modelMapper.map(transportEntity, TransportDto.class);
        if (transportEntity.getTrip() != null) {
            dto.setTripId(transportEntity.getTrip().getId());
        }
        return dto;
    }

    @Override
    public TransportEntity mapFrom(TransportDto transportDto) {
        if (transportDto == null) return null;
        TransportEntity entity = new TransportEntity();
        entity.setId(transportDto.getId());
        entity.setType(transportDto.getType());
        entity.setDepartureDate(transportDto.getDepartureDate());
        entity.setDepartureTime(transportDto.getDepartureTime());
        entity.setArrivalDate(transportDto.getArrivalDate());
        entity.setArrivalTime(transportDto.getArrivalTime());
        return entity;
    }
}