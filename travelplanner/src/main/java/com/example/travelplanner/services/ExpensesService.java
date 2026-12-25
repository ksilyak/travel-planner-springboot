package com.example.travelplanner.services;

import com.example.travelplanner.domain.dto.ExpenseDto;

import java.util.List;
import java.util.Optional;

public interface ExpensesService {
    public Optional<ExpenseDto> save(Long tripId, ExpenseDto expenseDto);

    public List<ExpenseDto> findAll(Long tripId);

    public Optional<ExpenseDto> findOne(Long id);

    public Optional<ExpenseDto> update(Long id, ExpenseDto expenseDto);

    public void delete(Long id);
}
