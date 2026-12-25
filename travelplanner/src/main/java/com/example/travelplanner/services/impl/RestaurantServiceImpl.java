package com.example.travelplanner.services.impl;

import com.example.travelplanner.domain.dto.ExpenseDto;
import com.example.travelplanner.domain.dto.RestaurantDto;
import com.example.travelplanner.domain.entities.ActivityEntity;
import com.example.travelplanner.domain.entities.ExpenseEntity;
import com.example.travelplanner.domain.entities.RestaurantEntity;
import com.example.travelplanner.domain.entities.TripEntity;
import com.example.travelplanner.mappers.Mapper;
import com.example.travelplanner.repositories.ExpensesRepository;
import com.example.travelplanner.repositories.RestaurantRepository;
import com.example.travelplanner.repositories.TripRepository;
import com.example.travelplanner.services.RestaurantService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class RestaurantServiceImpl implements RestaurantService {
    private final RestaurantRepository restaurantRepository;
    private final TripRepository tripRepository;
    private final Mapper<RestaurantEntity, RestaurantDto> restaurantMapper;
    private final ExpensesRepository expensesRepository;
    private final Mapper<ExpenseEntity, ExpenseDto> expenseMapper;

    public RestaurantServiceImpl(
            RestaurantRepository restaurantRepository,
            TripRepository tripRepository,
            Mapper<RestaurantEntity, RestaurantDto> restaurantMapper,
            ExpensesRepository expensesRepository,
            Mapper<ExpenseEntity, ExpenseDto> expenseMapper
    ) {
        this.restaurantRepository = restaurantRepository;
        this.tripRepository = tripRepository;
        this.restaurantMapper = restaurantMapper;
        this.expensesRepository = expensesRepository;
        this.expenseMapper = expenseMapper;
    }

    @Override
    @Transactional
    public Optional<RestaurantDto> save(long tripId, RestaurantDto dto) {
        TripEntity tripEntity = tripRepository.findById(tripId)
                .orElseThrow(() -> new RuntimeException("Trip not found"));

        RestaurantEntity restaurantEntity = restaurantMapper.mapFrom(dto);
        restaurantEntity.setTrip(tripEntity);

        ExpenseEntity savedExpense = buildAndSaveExpenseIfPresent(
                tripEntity,
                restaurantEntity.getExpense(),
                dto.getExpense(),
                dto
        );
        restaurantEntity.setExpense(savedExpense);

        RestaurantEntity savedRestaurantEntity = restaurantRepository.save(restaurantEntity);
        if (savedExpense != null) {
            savedExpense.setRestaurant(savedRestaurantEntity);
        }

        RestaurantDto result = restaurantMapper.mapTo(savedRestaurantEntity);
        if (savedExpense != null) {
            ExpenseDto expenseDto = expenseMapper.mapTo(savedExpense);
            expenseDto.setRestaurant(null);
            result.setExpense(expenseDto);
        }

        return Optional.of(result);
    }

    @Override
    public List<RestaurantDto> findAll(long tripId) {
        TripEntity trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new RuntimeException("Trip not found"));
        return restaurantRepository.findAllByTrip(trip)
                .stream()
                .map(restaurantMapper::mapTo)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<RestaurantDto> findOne(long id) {
        Optional<RestaurantEntity> restaurantEntity = restaurantRepository.findById(id);
        return restaurantEntity.map(restaurantMapper::mapTo);
    }

    @Override
    @Transactional
    public Optional<RestaurantDto> update(long id, RestaurantDto dto) {
        Optional<RestaurantEntity> restaurantEntity = restaurantRepository.findById(id);
        if (restaurantEntity.isEmpty()) {
            return Optional.empty();
        }

        RestaurantEntity restaurantEntity1 = restaurantEntity.get();
        TripEntity targetTrip = restaurantEntity1.getTrip();

        if (dto.getTripId() != null) {
            targetTrip = tripRepository.findById(dto.getTripId())
                    .orElseThrow(() -> new RuntimeException("Trip not found"));
            restaurantEntity1.setTrip(targetTrip);
        }
        if (dto.getAddress() != null) {
            restaurantEntity1.setAddress(dto.getAddress());
        }
        if (dto.getDate() != null) {
            restaurantEntity1.setDate(dto.getDate());
        }
        if (dto.getTime() != null) {
            restaurantEntity1.setTime(dto.getTime());
        }
        if (dto.getName() != null) {
            restaurantEntity1.setName(dto.getName());
        }

        ExpenseEntity existingExpense = restaurantEntity1.getExpense();
        ExpenseEntity savedExpense = buildAndSaveExpenseIfPresent(
                targetTrip,
                existingExpense,
                dto.getExpense(),
                dto
        );
        if (savedExpense != null) {
            restaurantEntity1.setExpense(savedExpense);
            savedExpense.setRestaurant(restaurantEntity1);
        }

        RestaurantEntity savedRestaurantEntity = restaurantRepository.save(restaurantEntity1);

        RestaurantDto result = restaurantMapper.mapTo(savedRestaurantEntity);
        ExpenseEntity expenseToReturn = savedExpense != null ? savedExpense : savedRestaurantEntity.getExpense();
        if (expenseToReturn != null) {
            ExpenseDto expenseDto = expenseMapper.mapTo(expenseToReturn);
            expenseDto.setRestaurant(null);
            result.setExpense(expenseDto);
        }

        return Optional.of(result);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        RestaurantEntity restaurant = restaurantRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Restaurant not found: " + id));

        ExpenseEntity expense = restaurant.getExpense();
        if (expense != null) {
            expense.setRestaurant(null);
            restaurant.setExpense(null);
            expensesRepository.delete(expense);
            expensesRepository.flush();
        }

        restaurantRepository.delete(restaurant);
        restaurantRepository.flush();
    }


    private ExpenseEntity buildAndSaveExpenseIfPresent(
            TripEntity trip,
            ExpenseEntity mappedExpense,
            ExpenseDto expenseDto,
            RestaurantDto restaurantDto
    ) {
        if (expenseDto == null || expenseDto.getAmount() == null || expenseDto.getAmount().signum() <= 0) {
            return null;
        }

        ExpenseEntity expenseEntity = mappedExpense != null ? mappedExpense : new ExpenseEntity();
        expenseEntity.setTrip(trip);
        expenseEntity.setAmount(expenseDto.getAmount());
        expenseEntity.setCurrency(
                expenseDto.getCurrency() != null && !expenseDto.getCurrency().isBlank()
                        ? expenseDto.getCurrency()
                        : "EUR"
        );
        expenseEntity.setDescription(
                expenseDto.getDescription() != null && !expenseDto.getDescription().isBlank()
                        ? expenseDto.getDescription()
                        : "Restaurant: " + restaurantDto.getName()
        );
        expenseEntity.setCategory(
                expenseDto.getCategory() != null && !expenseDto.getCategory().isBlank()
                        ? expenseDto.getCategory()
                        : "Food"
        );
        expenseEntity.setDate(expenseDto.getDate() != null ? expenseDto.getDate() : restaurantDto.getDate());

        return expensesRepository.save(expenseEntity);
    }
}