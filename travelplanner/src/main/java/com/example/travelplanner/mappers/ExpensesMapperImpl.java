package com.example.travelplanner.mappers;

import com.example.travelplanner.domain.dto.ExpenseDto;
import com.example.travelplanner.domain.entities.ExpenseEntity;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Component;

@Component
public class ExpensesMapperImpl implements Mapper<ExpenseEntity, ExpenseDto> {

    private final ModelMapper modelMapper;

    public ExpensesMapperImpl(ModelMapper modelMapper) {
        this.modelMapper = modelMapper;
    }

    @Override
    public ExpenseDto mapTo(ExpenseEntity expensesEntity) {
        if (expensesEntity == null) {
            return null;
        }
        ExpenseDto dto = modelMapper.map(expensesEntity, ExpenseDto.class);
        dto.setTrip(null);
        dto.setActivity(null);
        dto.setRestaurant(null);
        dto.setTransport(null);
        return dto;
    }

    @Override
    public ExpenseEntity mapFrom(ExpenseDto expensesDto) {
        if (expensesDto == null) {
            return null;
        }
        ExpenseEntity entity = new ExpenseEntity();
        entity.setId(expensesDto.getId());
        entity.setDescription(expensesDto.getDescription());
        entity.setAmount(expensesDto.getAmount());
        entity.setCurrency(expensesDto.getCurrency());
        entity.setDate(expensesDto.getDate());
        entity.setDate2(expensesDto.getDate2());
        entity.setCategory(expensesDto.getCategory());
        return entity;
    }
}