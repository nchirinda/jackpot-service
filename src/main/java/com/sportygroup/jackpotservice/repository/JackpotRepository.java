package com.sportygroup.jackpotservice.repository;

import com.sportygroup.jackpotservice.model.entity.Jackpot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface JackpotRepository extends JpaRepository<Jackpot, UUID> {
}
