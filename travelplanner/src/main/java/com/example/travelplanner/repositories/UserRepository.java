package com.example.travelplanner.repositories;

import com.example.travelplanner.domain.entities.UserEntity;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends CrudRepository<UserEntity, Long> {
    Optional<UserEntity> findByUsername(String username);

    Optional<UserEntity> findByEmail(String email);

    Optional<UserEntity> findByEmailChangeToken(String token);

    boolean existsByEmail(String email);

    boolean existsByPendingEmail(String pendingEmail);
}