package com.example.travelplanner.domain.entities;

import jakarta.persistence.*;
import lombok.*;

import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Builder
@Table(name="restaurants")
public class RestaurantEntity {
    @Id
    @GeneratedValue(strategy =  GenerationType.SEQUENCE, generator="restarurants_seq_id")
    private Long id;
    private String name;
    private String address;
    private LocalDate date;
    private LocalTime time;
    @ManyToOne
    @JoinColumn(name = "trip_id")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private TripEntity trip;

    @OneToOne(mappedBy = "restaurant", cascade = CascadeType.REMOVE, orphanRemoval = true)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private ExpenseEntity expense;

}
