package com.MedIA.backend.repositories;

import com.MedIA.backend.entities.user;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<user, Long> {
    // Utile plus tard pour l'authentification et la sécurité (Login)
    Optional<user> findByEmail(String email);
}