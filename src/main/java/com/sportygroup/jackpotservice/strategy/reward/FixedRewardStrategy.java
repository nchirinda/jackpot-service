package com.sportygroup.jackpotservice.strategy.reward;

import com.sportygroup.jackpotservice.model.entity.Jackpot;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Random;

/**
 * Fixed reward: a flat percentage chance of winning on every bet evaluation.
 * e.g. 10% means every bet has a 1 in 10 chance of winning the jackpot.
 */
@Component
public class FixedRewardStrategy implements RewardStrategy {

    private final Random random = new Random();

    @Override
    public boolean evaluate(Jackpot jackpot) {
        BigDecimal chancePercentage = jackpot.getFixedRewardChancePercentage();
        double chance = chancePercentage.doubleValue() / 100.0;
        return random.nextDouble() < chance;
    }
}
