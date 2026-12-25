package com.example.travelplanner.controllers;

import com.example.travelplanner.domain.dto.TripDto;
import com.example.travelplanner.services.TripService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
public class TripController {
    private TripService tripService;

    public TripController(TripService tripService) {
        this.tripService = tripService;
    }

    @PostMapping(path="/trips")
    public ResponseEntity<TripDto> createTrip( @RequestBody TripDto tripDto){
        //System.out.println("CREATE TRIP CONTROLLER REACHED");
        Optional<TripDto> savedTrip=tripService.save( tripDto);
        return new ResponseEntity<>(savedTrip.get(), HttpStatus.CREATED);
    }

    @GetMapping(path = "/trips")
    public List<TripDto> getTrips(@RequestParam(required = false) Long userId) {
        if (userId != null) {
            return tripService.findAll(userId);
        }
        return tripService.findAll();
    }

    @GetMapping(path="/trips/{id}")
    public ResponseEntity<TripDto> getTrip(@PathVariable Long id) {
        Optional<TripDto> trip = tripService.findOne(id);
        return trip.map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PutMapping(path="/trips/{id}")
    public ResponseEntity<TripDto> updateTrip(@PathVariable Long id, @RequestBody TripDto tripDto){
        if(!tripService.findOne(id).isPresent()){
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        } else{
            Optional<TripDto> trip = tripService.update(id, tripDto);
            return new ResponseEntity<>(trip.get(), HttpStatus.OK);
        }
    }

    @DeleteMapping(path="/trips/{id}")
    public ResponseEntity<TripDto> deleteTrip(@PathVariable Long id){
        if(!tripService.findOne(id).isPresent()){
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }else{
            tripService.delete(id);
            return new ResponseEntity<>(HttpStatus.NO_CONTENT);
        }
    }
}
