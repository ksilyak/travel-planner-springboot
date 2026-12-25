package com.example.travelplanner.services.impl;

import com.example.travelplanner.domain.dto.ActivityDto;
import com.example.travelplanner.domain.dto.ExpenseDto;
import com.example.travelplanner.domain.entities.ActivityEntity;
import com.example.travelplanner.domain.entities.ExpenseEntity;
import com.example.travelplanner.domain.entities.TripEntity;
import com.example.travelplanner.mappers.Mapper;
import com.example.travelplanner.repositories.ActivityRepository;
import com.example.travelplanner.repositories.ExpensesRepository;
import com.example.travelplanner.repositories.TripRepository;
import com.example.travelplanner.services.ActivityService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ActivityServiceImpl implements ActivityService {
    private final ActivityRepository activityRepository;
    private final Mapper<ActivityEntity, ActivityDto> activityMapper;
    private final TripRepository tripRepository;
    private final ExpensesRepository expensesRepository;
    private final Mapper<ExpenseEntity, ExpenseDto> expenseMapper;

    public ActivityServiceImpl(
            ActivityRepository activityRepository,
            Mapper<ActivityEntity, ActivityDto> activityMapper,
            TripRepository tripRepository,
            ExpensesRepository expensesRepository,
            Mapper<ExpenseEntity, ExpenseDto> expenseMapper
    ) {
        this.activityRepository = activityRepository;
        this.activityMapper = activityMapper;
        this.tripRepository = tripRepository;
        this.expensesRepository = expensesRepository;
        this.expenseMapper = expenseMapper;
    }

    @Override
    @Transactional
    public Optional<ActivityDto> save(Long tripId, ActivityDto activityDto) {
        TripEntity trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new RuntimeException("Trip not found"));

        ActivityEntity activityEntity = activityMapper.mapFrom(activityDto);
        activityEntity.setTrip(trip);

        ExpenseEntity savedExpense = buildAndSaveExpenseIfPresent(
                trip,
                activityEntity.getExpense(),
                activityDto.getExpense(),
                activityDto
        );
        activityEntity.setExpense(savedExpense);

        ActivityEntity savedActivityEntity = activityRepository.save(activityEntity);
        if (savedExpense != null) {
            savedExpense.setActivity(savedActivityEntity);
        }

        ActivityDto result = activityMapper.mapTo(savedActivityEntity);
        if (savedExpense != null) {
            ExpenseDto expenseDto = expenseMapper.mapTo(savedExpense);
            expenseDto.setActivity(null);
            result.setExpense(expenseDto);
        }

        return Optional.of(result);
    }

    @Override
    public List<ActivityDto> findAll(Long tripId) {
        TripEntity trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new RuntimeException("Trip not found"));

        return activityRepository.findAllByTrip(trip)
                .stream()
                .map(activityMapper::mapTo)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<ActivityDto> findOne(Long id) {
        Optional<ActivityEntity> activityEntity = activityRepository.findById(id);
        return activityEntity.map(activityMapper::mapTo);
    }

    @Override
    @Transactional
    public Optional<ActivityDto> update(Long id, ActivityDto activityDto) {
        Optional<ActivityEntity> existingActivityEntity = activityRepository.findById(id);
        if (existingActivityEntity.isEmpty()) {
            return Optional.empty();
        }

        ActivityEntity activityEntity = existingActivityEntity.get();
        TripEntity targetTrip = activityEntity.getTrip();

        if (activityDto.getTripId() != null) {
            targetTrip = tripRepository.findById(activityDto.getTripId())
                    .orElseThrow(() -> new RuntimeException("Trip not found"));
            activityEntity.setTrip(targetTrip);
        }
        if (activityDto.getDescription() != null) {
            activityEntity.setDescription(activityDto.getDescription());
        }
        if (activityDto.getName() != null) {
            activityEntity.setName(activityDto.getName());
        }
        if (activityDto.getLocation() != null) {
            activityEntity.setLocation(activityDto.getLocation());
        }
        if (activityDto.getTime() != null) {
            activityEntity.setTime(activityDto.getTime());
        }
        if (activityDto.getDate() != null) {
            activityEntity.setDate(activityDto.getDate());
        }

        ExpenseEntity existingExpense = activityEntity.getExpense();
        ExpenseEntity savedExpense = buildAndSaveExpenseIfPresent(
                targetTrip,
                existingExpense,
                activityDto.getExpense(),
                activityDto
        );
        if (savedExpense != null) {
            activityEntity.setExpense(savedExpense);
            savedExpense.setActivity(activityEntity);
        }

        ActivityEntity savedActivityEntity = activityRepository.save(activityEntity);

        ActivityDto result = activityMapper.mapTo(savedActivityEntity);
        ExpenseEntity expenseToReturn = savedExpense != null ? savedExpense : savedActivityEntity.getExpense();
        if (expenseToReturn != null) {
            ExpenseDto expenseDto = expenseMapper.mapTo(expenseToReturn);
            expenseDto.setActivity(null);
            result.setExpense(expenseDto);
        }

        return Optional.of(result);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        ActivityEntity activity = activityRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Activity not found: " + id));

        ExpenseEntity expense = activity.getExpense();
        if (expense != null) {
            expense.setActivity(null);
            activity.setExpense(null);
            expensesRepository.delete(expense);
            expensesRepository.flush();
        }

        activityRepository.delete(activity);
        activityRepository.flush();
    }

    private ExpenseEntity buildAndSaveExpenseIfPresent(
            TripEntity trip,
            ExpenseEntity mappedExpense,
            ExpenseDto expenseDto,
            ActivityDto activityDto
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
                        : "Activity: " + activityDto.getName()
        );
        expenseEntity.setCategory(
                expenseDto.getCategory() != null && !expenseDto.getCategory().isBlank()
                        ? expenseDto.getCategory()
                        : "Activities"
        );
        expenseEntity.setDate(expenseDto.getDate() != null ? expenseDto.getDate() : activityDto.getDate());

        return expensesRepository.save(expenseEntity);
    }
}