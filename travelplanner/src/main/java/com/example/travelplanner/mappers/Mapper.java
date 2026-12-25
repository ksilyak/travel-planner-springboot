package com.example.travelplanner.mappers;

public interface Mapper<A, B> {
    //Entity->DTO
    B mapTo(A a);
    //DTO->Entity
    A mapFrom(B b);
}
