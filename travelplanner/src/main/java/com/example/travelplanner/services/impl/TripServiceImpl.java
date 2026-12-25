
package com.example.travelplanner.services.impl;

import com.example.travelplanner.domain.dto.TripDto;
import com.example.travelplanner.domain.entities.TripEntity;
import com.example.travelplanner.domain.entities.UserEntity;
import com.example.travelplanner.mappers.Mapper;
import com.example.travelplanner.repositories.TripRepository;
import com.example.travelplanner.repositories.UserRepository;
import com.example.travelplanner.services.TripService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

@Service
public class TripServiceImpl implements TripService {

    private final TripRepository tripRepository;
    private final UserRepository userRepository;
    private final Mapper<TripEntity, TripDto> tripMapper;

    public TripServiceImpl(
            TripRepository tripRepository,
            UserRepository userRepository,
            Mapper<TripEntity, TripDto> tripMapper) {
        this.tripRepository = tripRepository;
        this.userRepository = userRepository;
        this.tripMapper = tripMapper;
    }

    @Override
    public Optional<TripDto> save( TripDto tripDto) {
        TripEntity tripEntity = tripMapper.mapFrom(tripDto);

        UserEntity user = userRepository.findById(tripDto.getUser().getId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        tripEntity.setUser(user);

        TripEntity savedTripEntity = tripRepository.save(tripEntity);

        return Optional.of(tripMapper.mapTo(savedTripEntity));
    }

    @Override
    public List<TripDto> findAll(Long userId) {

        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return tripRepository.findAllByUser(user)
                .stream()
                .map(tripMapper::mapTo)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<TripDto> findOne(Long id) {
        Optional<TripEntity> tripEntity = tripRepository.findById(id);
        return tripEntity.map(tripMapper::mapTo);
    }
    @Override
    public Optional<TripDto> update(Long id, TripDto tripDto) {
        Optional<TripEntity> existingTripEntity = tripRepository.findById(id);
        if (existingTripEntity.isEmpty()) {
            return Optional.empty();
        }

        TripEntity tripEntity = existingTripEntity.get();

        if (tripDto.getUser() != null && tripDto.getUser().getId() != null) {
            UserEntity user = userRepository.findById(tripDto.getUser().getId())
                    .orElseThrow(() -> new RuntimeException("User not found"));
            tripEntity.setUser(user);
        }

        if (tripDto.getDescription() != null) {
            tripEntity.setDescription(tripDto.getDescription());
        }
        if (tripDto.getName() != null) {
            tripEntity.setName(tripDto.getName());
        }
        if (tripDto.getEnd_date() != null) {
            tripEntity.setEndDate(tripDto.getEnd_date());
        }
        if (tripDto.getProfilePicture() != null) {
            tripEntity.setProfilePicture(tripDto.getProfilePicture());
        }
        if (tripDto.getStart_date() != null) {
            tripEntity.setStartDate(tripDto.getStart_date());
        }

        TripEntity savedTripEntity = tripRepository.save(tripEntity);
        return Optional.of(tripMapper.mapTo(savedTripEntity));
    }

    @Override
    public void delete(Long id){
        tripRepository.deleteById(id);
    }

    @Override
    public List<TripDto> findAll() {
        return StreamSupport.stream(tripRepository.findAll().spliterator(), false)
                .map(tripMapper::mapTo)
                .collect(Collectors.toList());
    }
}
