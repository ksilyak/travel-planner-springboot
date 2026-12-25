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
@Builder
@Entity
@Table(name="transports")
public class TransportEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "trips_seq_id")
    private Long id;
    private String type;
    private LocalDate departureDate;
    private LocalDate arrivalDate;
    private LocalTime departureTime;
    private LocalTime arrivalTime;
    @ManyToOne
    @JoinColumn(name = "trip_id")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private TripEntity trip;

    @OneToOne(mappedBy = "transport", cascade = CascadeType.REMOVE, orphanRemoval = true)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private ExpenseEntity expense;

}
