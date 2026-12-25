package com.example.travelplanner.controllers;

import com.example.travelplanner.domain.dto.ExpenseDto;
import com.example.travelplanner.services.ExpensesService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
public class ExpenseController {
    private ExpensesService expensesService;
    public ExpenseController(ExpensesService expensesService) {
        this.expensesService = expensesService;
    }

    @PostMapping(path="/trips/{tripId}/expenses")
    public ResponseEntity<ExpenseDto> createExpense(@PathVariable("tripId") Long tripId, @RequestBody ExpenseDto expenseDto) {
        Optional<ExpenseDto> savedExpenseDto=expensesService.save(tripId, expenseDto);
        return new ResponseEntity<>(savedExpenseDto.get(), HttpStatus.CREATED);
    }

    @GetMapping(path="/trips/{tripId}/expenses")
    public ResponseEntity<List<ExpenseDto>> getExpenses(@PathVariable("tripId") Long tripId) {
        List<ExpenseDto> list=expensesService.findAll(tripId);
        return new ResponseEntity<>(list, HttpStatus.OK);
    }

    @GetMapping(path="/expenses/{id}")
    public ResponseEntity<ExpenseDto> getExpense(@PathVariable("id") Long id){
        Optional<ExpenseDto> expenseDto=expensesService.findOne(id);
        return  new ResponseEntity<>(expenseDto.get(), HttpStatus.OK);
    }

    @PutMapping(path="/expenses/{id}")
    public ResponseEntity<ExpenseDto> updateExpense(@PathVariable("id") Long id, @RequestBody ExpenseDto expenseDto){
        Optional<ExpenseDto> updatedExpenseDto=expensesService.update(id, expenseDto);
        return  new ResponseEntity<>(updatedExpenseDto.get(), HttpStatus.OK);
    }

    @DeleteMapping(path="/expenses/{id}")
    public ResponseEntity<ExpenseDto> deleteExpense(@PathVariable("id") Long id){
        expensesService.delete(id);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }
}
