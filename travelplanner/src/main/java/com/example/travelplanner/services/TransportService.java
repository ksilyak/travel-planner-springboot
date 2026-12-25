package com.example.travelplanner.services;

import com.example.travelplanner.domain.dto.TransportDto;

import java.util.List;
import java.util.Optional;
public interface TransportService {
    public Optional<TransportDto> save(Long tripId, TransportDto transportDto);

    public List<TransportDto> findAll(Long tripId);

    public Optional<TransportDto> findOne(Long id);

    public Optional<TransportDto> update(Long id, TransportDto transportDto);

    public void delete(Long id);
}
