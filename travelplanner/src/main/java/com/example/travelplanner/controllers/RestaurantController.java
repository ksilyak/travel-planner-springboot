package com.example.travelplanner.controllers;

import com.example.travelplanner.domain.dto.RestaurantDto;
import com.example.travelplanner.services.RestaurantService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
public class RestaurantController {
    private RestaurantService restaurantService;
    public RestaurantController(RestaurantService restaurantService){
        this.restaurantService = restaurantService;
    }

    @PostMapping(path="/trips/{tripId}/restaurants")
    public ResponseEntity<RestaurantDto> addRestaurant(@PathVariable("tripId") long tripId, @RequestBody RestaurantDto dto){
        Optional<RestaurantDto> savedRestaurantDto=restaurantService.save(tripId, dto);
        return new  ResponseEntity<>(savedRestaurantDto.get(), HttpStatus.OK);
    }

    @GetMapping(path="/trips/{tripId}/restaurants")
    public ResponseEntity<List<RestaurantDto>> getRestaurants(@PathVariable("tripId") long tripId){
        List<RestaurantDto> list=restaurantService.findAll(tripId);
        return new ResponseEntity<>(list, HttpStatus.OK);
    }

    @GetMapping(path="/restaurants/{id}")
    public ResponseEntity<RestaurantDto> getRestaurant(@PathVariable("id") long id){
        Optional<RestaurantDto> restaurantDto=restaurantService.findOne(id);
        return new  ResponseEntity<>(restaurantDto.get(), HttpStatus.OK);
    }

    @PutMapping(path="/restaurants/{id}")
    public ResponseEntity<RestaurantDto> updateRestaurant(@PathVariable("id") long id, @RequestBody RestaurantDto dto){
        Optional<RestaurantDto> restaurantDto=restaurantService.update(id, dto);
        return new  ResponseEntity<>(restaurantDto.get(), HttpStatus.OK);
    }

    @DeleteMapping(path="/restaurants/{id}")
    public ResponseEntity<RestaurantDto> deleteRestaurant(@PathVariable("id") long id){
        restaurantService.delete(id);
        return new  ResponseEntity<>(HttpStatus.NO_CONTENT);

    }
}
