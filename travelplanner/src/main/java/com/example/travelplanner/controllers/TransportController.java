package com.example.travelplanner.controllers;

import com.example.travelplanner.domain.dto.ActivityDto;
import com.example.travelplanner.domain.dto.TransportDto;
import com.example.travelplanner.services.TransportService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
public class TransportController {
    private TransportService transportService;
    public TransportController(TransportService transportService){
        this.transportService = transportService;
    }

    @PostMapping(path="/trips/{tripId}/transports")
    public ResponseEntity<TransportDto> addActivity(@PathVariable Long tripId, @RequestBody TransportDto transportDto){
        Optional<TransportDto> savedTransportDto=transportService.save(tripId, transportDto);
        return new ResponseEntity<>(savedTransportDto.get(), HttpStatus.CREATED);
    }

    @GetMapping(path="/trips/{tripId}/transports")
    public ResponseEntity<List<TransportDto>> getAll(@PathVariable Long tripId){
        List<TransportDto> list=transportService.findAll(tripId);
        return new ResponseEntity<>(list, HttpStatus.OK);
    }

    @GetMapping(path="/transports/{id}")
    public ResponseEntity<TransportDto> getById(@PathVariable Long id){
        Optional<TransportDto> transportDto=transportService.findOne(id);
        return  new ResponseEntity<>(transportDto.get(), HttpStatus.OK);
    }

    @PutMapping(path="/transports/{id}")
    public ResponseEntity<TransportDto> update(@PathVariable Long id, @RequestBody TransportDto transportDto){
        Optional<TransportDto> updatedTransportDto=transportService.update(id, transportDto);
        return new ResponseEntity<>(updatedTransportDto.get(), HttpStatus.OK);
    }

    @DeleteMapping(path="/transports/{id}")
    public ResponseEntity<TransportDto> delete(@PathVariable Long id){
        transportService.delete(id);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }
}
