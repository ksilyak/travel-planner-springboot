package com.example.travelplanner.controllers;

import com.example.travelplanner.domain.dto.ActivityDto;
import com.example.travelplanner.domain.entities.ActivityEntity;
import com.example.travelplanner.services.ActivityService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
public class ActivityController {
    private ActivityService activityService;
    public ActivityController(ActivityService activityService) {
        this.activityService = activityService;
    }

    @PostMapping(path="/trips/{tripId}/activities")
    public ResponseEntity<ActivityDto> addActivity(@PathVariable Long tripId, @RequestBody ActivityDto activity){
        Optional<ActivityDto> newActivity=activityService.save(tripId, activity);
        return new ResponseEntity<>(newActivity.get(), HttpStatus.CREATED);
    }

    @GetMapping(path="/trips/{tripId}/activities")
    public List<ActivityDto> getActivities(@PathVariable Long tripId){
        List<ActivityDto> allTrips=activityService.findAll(tripId);
        return allTrips;
    }

    @GetMapping(path="/activities/{id}")
    public ResponseEntity<ActivityDto> getActivityById(@PathVariable Long id){
        Optional<ActivityDto> activityDto=activityService.findOne(id);
        return new ResponseEntity<>(activityDto.get(), HttpStatus.OK);
    }

    @PutMapping(path="/activities/{id}")
    public ResponseEntity<ActivityDto> updateActivity(@PathVariable Long id, @RequestBody ActivityDto activityDto){
        if(!activityService.findOne(id).isPresent()){
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }else{
            Optional<ActivityDto> updatedActivityDto=activityService.update(id, activityDto);
            return  new ResponseEntity<>(updatedActivityDto.get(), HttpStatus.OK);
        }
    }

    @DeleteMapping(path="/activities/{id}")
    public ResponseEntity<ActivityDto> deleteActivity(@PathVariable Long id){
        activityService.delete(id);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }
}
