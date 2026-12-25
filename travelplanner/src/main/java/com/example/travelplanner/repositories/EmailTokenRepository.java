package com.example.travelplanner.repositories;

import com.example.travelplanner.domain.entities.EmailTokenEntity;
import com.example.travelplanner.domain.entities.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EmailTokenRepository extends JpaRepository<EmailTokenEntity, Long> {
    Optional<EmailTokenEntity> findByToken(String token);
    void deleteAllByUser(UserEntity user);
}