package com.sportygroup.jackpotservice.strategy.reward;

import com.sportygroup.jackpotservice.model.entity.Jackpot;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Random;

/**
 * Variable reward: chance grows as the pool grows.
 * When pool reaches poolLimit, chance becomes 100% (guaranteed win).
 *
 * Formula:
 *   chance = initialChance + ((currentPool / poolLimit) * (100 - initialChance))
 *   chance is capped at 100%.
 *
 * Example:
 *   initialChance = 2%, poolLimit = 10000, currentPool = 5000
 *   chance = 2 + ((5000/10000) * (100-2)) = 2 + (0.5 * 98) = 2 + 49 = 51%
 */
@Component
public class VariableRewardStrategy implements RewardStrategy {

    private final Random random = new Random();

    @Override
    public boolean evaluate(Jackpot jackpot) {
        BigDecimal currentPool = jackpot.getCurrentPoolValue();
        BigDecimal poolLimit = jackpot.getVariableRewardPoolLimit();
        BigDecimal initialChance = jackpot.getVariableRewardInitialChancePercentage();

        // If pool has hit or exceeded the limit — guaranteed win
        if (currentPool.compareTo(poolLimit) >= 0) {
            return true;
        }

        // chance = initialChance + (currentPool / poolLimit) * (100 - initialChance)
        BigDecimal poolRatio = currentPool.divide(poolLimit, 10, RoundingMode.HALF_UP);
        BigDecimal remaining = BigDecimal.valueOf(100).subtract(initialChance);
        BigDecimal effectiveChance = initialChance.add(poolRatio.multiply(remaining));

        // Cap at 100
        if (effectiveChance.compareTo(BigDecimal.valueOf(100)) > 0) {
            effectiveChance = BigDecimal.valueOf(100);
        }

        double chance = effectiveChance.doubleValue() / 100.0;
        return random.nextDouble() < chance;
    }
}
