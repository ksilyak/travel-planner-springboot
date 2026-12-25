package com.example.travelplanner.services.impl;

import com.example.travelplanner.domain.dto.ExpenseDto;
import com.example.travelplanner.domain.entities.*;
import com.example.travelplanner.mappers.Mapper;
import com.example.travelplanner.repositories.*;
import com.example.travelplanner.services.ExpensesService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ExpensesServiceImpl implements ExpensesService {
    private ExpensesRepository expensesRepository;
    private TripRepository tripRepository;
    private RestaurantRepository restaurantRepository;
    private ActivityRepository activityRepository;
    private TransportRepository transportRepository;
    private Mapper<ExpenseEntity, ExpenseDto> expenseMapper;

    public  ExpensesServiceImpl(ExpensesRepository expensesRepository,  TripRepository tripRepository, RestaurantRepository restaurantRepository, ActivityRepository activityRepository, TransportRepository transportRepository, Mapper<ExpenseEntity, ExpenseDto> expenseEntityMapper) {
        this.expensesRepository = expensesRepository;
        this.tripRepository = tripRepository;
        this.restaurantRepository = restaurantRepository;
        this.activityRepository = activityRepository;
        this.transportRepository = transportRepository;
        this.expenseMapper = expenseEntityMapper;
    }
    @Override
    public Optional<ExpenseDto> save(Long tripId, ExpenseDto expenseDto){
        ExpenseEntity expenseEntity=expenseMapper.mapFrom(expenseDto);
        TripEntity trip=tripRepository.findById(tripId).orElseThrow(() -> new RuntimeException("Trip not found"));
        expenseEntity.setTrip(trip);

        if (expenseDto.getRestaurant() != null
                && expenseDto.getRestaurant().getId() != null) {

            RestaurantEntity restaurant = restaurantRepository
                    .findById(expenseDto.getRestaurant().getId())
                    .orElseThrow(() -> new RuntimeException("Restaurant not found"));

            expenseEntity.setRestaurant(restaurant);
        }

        if (expenseDto.getTransport() != null
                && expenseDto.getTransport().getId() != null) {

            TransportEntity transport = transportRepository
                    .findById(expenseDto.getTransport().getId())
                    .orElseThrow(() -> new RuntimeException("Transport not found"));

            expenseEntity.setTransport(transport);
        }

        if (expenseDto.getActivity() != null
                && expenseDto.getActivity().getId() != null) {

           ActivityEntity activity = activityRepository
                    .findById(expenseDto.getActivity().getId())
                    .orElseThrow(() -> new RuntimeException("Activity not found"));

            expenseEntity.setActivity(activity);
        }
        ExpenseEntity savedExpenseEntity=expensesRepository.save(expenseEntity);
        return Optional.of(expenseMapper.mapTo(savedExpenseEntity));
    }

    @Override
    public List<ExpenseDto> findAll(Long tripId){
       TripEntity trip=tripRepository.findById(tripId).orElseThrow(() -> new RuntimeException("Trip not found"));
       return expensesRepository.findAllByTrip(trip)
               .stream()
               .map(expenseMapper::mapTo)
               .collect(Collectors.toList());
    }

    @Override
    public Optional<ExpenseDto> findOne(Long id){
        ExpenseEntity expenseEntity=expensesRepository.findById(id).orElseThrow(() -> new RuntimeException("Expense not found"));
        return Optional.of(expenseMapper.mapTo(expenseEntity));
    }

    @Override
    public Optional<ExpenseDto> update(Long id, ExpenseDto expenseDto){
        Optional<ExpenseEntity> fromDatabase=expensesRepository.findById(id);
        if(fromDatabase.isEmpty()){
            return Optional.empty();
        }else{
            ExpenseEntity expenseEntity=fromDatabase.get();
            //ExpenseEntity expenseEntity=expenseMapper.mapFrom(expenseDto);
            if (expenseDto.getTrip() != null && expenseDto.getTrip().getId() != null) {
                TripEntity trip = tripRepository.findById(expenseDto.getTrip().getId())
                        .orElseThrow(() -> new RuntimeException("User not found"));
                expenseEntity.setTrip(trip);
            }
//            if(expenseDto.getActivity() != null){
//                expenseEntity.setActivity(expenseDto.getActivity());
//            }
//            if(expenseDto.getTransport() != null){
//                expenseEntity.setTransport(expenseDto.getTransport());
//            }
//            if(expenseDto.getRestaurant() != null){
//                expenseEntity.setRestaurant(expenseDto.getRestaurant());
//            }
            if(expenseDto.getAmount() != null){
                expenseEntity.setAmount(expenseDto.getAmount());
            }
            if(expenseDto.getDate() != null){
                expenseEntity.setDate(expenseDto.getDate());
            }
            if(expenseDto.getCategory() != null){
                expenseEntity.setCategory(expenseDto.getCategory());
            }
            if(expenseDto.getCurrency() != null){
                expenseEntity.setCurrency(expenseDto.getCurrency());
            }
            if(expenseDto.getDescription() != null){
                expenseEntity.setDescription(expenseDto.getDescription());
            }
            ExpenseEntity updatedExpenseEntity=expensesRepository.save(expenseEntity);
            return Optional.of(expenseMapper.mapTo(updatedExpenseEntity));
        }
    }

    @Override
    public void delete(Long id){
        expensesRepository.deleteById(id);
    }
}
