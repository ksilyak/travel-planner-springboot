package com.example.travelplanner.services.impl;

import com.example.travelplanner.domain.dto.ExpenseDto;
import com.example.travelplanner.domain.dto.TransportDto;
import com.example.travelplanner.domain.entities.ExpenseEntity;
import com.example.travelplanner.domain.entities.RestaurantEntity;
import com.example.travelplanner.domain.entities.TransportEntity;
import com.example.travelplanner.domain.entities.TripEntity;
import com.example.travelplanner.mappers.Mapper;
import com.example.travelplanner.repositories.ExpensesRepository;
import com.example.travelplanner.repositories.TransportRepository;
import com.example.travelplanner.repositories.TripRepository;
import com.example.travelplanner.services.TransportService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class TransportServiceImpl implements TransportService {
    private final TransportRepository transportRepository;
    private final TripRepository tripRepository;
    private final Mapper<TransportEntity, TransportDto> transportMapper;
    private final ExpensesRepository expensesRepository;
    private final Mapper<ExpenseEntity, ExpenseDto> expenseMapper;

    public TransportServiceImpl(
            TransportRepository transportRepository,
            TripRepository tripRepository,
            Mapper<TransportEntity, TransportDto> transportMapper,
            ExpensesRepository expensesRepository,
            Mapper<ExpenseEntity, ExpenseDto> expenseMapper
    ) {
        this.transportRepository = transportRepository;
        this.tripRepository = tripRepository;
        this.transportMapper = transportMapper;
        this.expensesRepository = expensesRepository;
        this.expenseMapper = expenseMapper;
    }

    @Override
    @Transactional
    public Optional<TransportDto> save(Long tripId, TransportDto transportDto) {
        TripEntity trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new RuntimeException("Trip not found"));

        TransportEntity transportEntity = transportMapper.mapFrom(transportDto);
        transportEntity.setTrip(trip);

        ExpenseEntity savedExpense = buildAndSaveExpenseIfPresent(
                trip,
                transportEntity.getExpense(),
                transportDto.getExpense(),
                transportDto
        );
        transportEntity.setExpense(savedExpense);

        TransportEntity savedTransportEntity = transportRepository.save(transportEntity);
        if (savedExpense != null) {
            savedExpense.setTransport(savedTransportEntity);
        }

        TransportDto result = transportMapper.mapTo(savedTransportEntity);
        if (savedExpense != null) {
            ExpenseDto expenseDto = expenseMapper.mapTo(savedExpense);
            expenseDto.setTransport(null);
            result.setExpense(expenseDto);
        }

        return Optional.of(result);
    }

    @Override
    public List<TransportDto> findAll(Long tripId) {
        TripEntity trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new RuntimeException("Trip not found"));

        return transportRepository.findAllByTrip(trip)
                .stream()
                .map(transportMapper::mapTo)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<TransportDto> findOne(Long id) {
        TransportEntity transportEntity = transportRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Transport not found"));
        return Optional.of(transportMapper.mapTo(transportEntity));
    }

    @Override
    @Transactional
    public Optional<TransportDto> update(Long id, TransportDto transportDto) {
        Optional<TransportEntity> transportEntity = transportRepository.findById(id);
        if (transportEntity.isEmpty()) {
            return Optional.empty();
        }

        TransportEntity transportEntity1 = transportEntity.get();
        TripEntity targetTrip = transportEntity1.getTrip();

        if (transportDto.getTripId() != null) {
            targetTrip = tripRepository.findById(transportDto.getTripId())
                    .orElseThrow(() -> new RuntimeException("Trip not found"));
            transportEntity1.setTrip(targetTrip);
        }
        if (transportDto.getArrivalDate() != null) {
            transportEntity1.setArrivalDate(transportDto.getArrivalDate());
        }
        if (transportDto.getDepartureDate() != null) {
            transportEntity1.setDepartureDate(transportDto.getDepartureDate());
        }
        if (transportDto.getType() != null) {
            transportEntity1.setType(transportDto.getType());
        }
        if (transportDto.getArrivalTime() != null) {
            transportEntity1.setArrivalTime(transportDto.getArrivalTime());
        }
        if (transportDto.getDepartureTime() != null) {
            transportEntity1.setDepartureTime(transportDto.getDepartureTime());
        }

        ExpenseEntity existingExpense = transportEntity1.getExpense();
        ExpenseEntity savedExpense = buildAndSaveExpenseIfPresent(
                targetTrip,
                existingExpense,
                transportDto.getExpense(),
                transportDto
        );
        if (savedExpense != null) {
            transportEntity1.setExpense(savedExpense);
            savedExpense.setTransport(transportEntity1);
        }

        TransportEntity updatedTransportEntity = transportRepository.save(transportEntity1);

        TransportDto result = transportMapper.mapTo(updatedTransportEntity);
        ExpenseEntity expenseToReturn = savedExpense != null ? savedExpense : updatedTransportEntity.getExpense();
        if (expenseToReturn != null) {
            ExpenseDto expenseDto = expenseMapper.mapTo(expenseToReturn);
            expenseDto.setTransport(null);
            result.setExpense(expenseDto);
        }

        return Optional.of(result);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        TransportEntity transport = transportRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Transport not found: " + id));

        ExpenseEntity expense = transport.getExpense();
        if (expense != null) {
            expense.setTransport(null);
            transport.setExpense(null);
            expensesRepository.delete(expense);
            expensesRepository.flush();
        }

        transportRepository.delete(transport);
        transportRepository.flush();
    }

    private ExpenseEntity buildAndSaveExpenseIfPresent(
            TripEntity trip,
            ExpenseEntity mappedExpense,
            ExpenseDto expenseDto,
            TransportDto transportDto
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
                        : "Transport: " + transportDto.getType()
        );
        expenseEntity.setCategory(
                expenseDto.getCategory() != null && !expenseDto.getCategory().isBlank()
                        ? expenseDto.getCategory()
                        : "Transport"
        );
        expenseEntity.setDate(expenseDto.getDate() != null ? expenseDto.getDate() : transportDto.getDepartureDate());

        return expensesRepository.save(expenseEntity);
    }
}