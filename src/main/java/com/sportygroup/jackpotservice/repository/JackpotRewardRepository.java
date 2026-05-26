package com.sportygroup.jackpotservice.repository;

import com.sportygroup.jackpotservice.model.entity.JackpotReward;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface JackpotRewardRepository extends JpaRepository<JackpotReward, Long> {
}
