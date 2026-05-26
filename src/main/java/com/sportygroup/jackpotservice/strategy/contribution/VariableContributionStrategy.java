package com.sportygroup.jackpotservice.strategy.contribution;

import com.sportygroup.jackpotservice.model.entity.Jackpot;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Variable contribution: starts high and decreases as the pool grows.
 *
 * Formula:
 *   effectivePercentage = initialPercentage - (decayRate * currentPoolValue)
 *   effectivePercentage is floored at 0.1% so there is always some contribution.
 *
 * Example:
 *   initialPercentage = 10%, decayRate = 0.001, currentPool = 500
 *   effectivePercentage = 10 - (0.001 * 500) = 10 - 0.5 = 9.5%
 */
@Component
public class VariableContributionStrategy implements ContributionStrategy {

    private static final BigDecimal MINIMUM_PERCENTAGE = BigDecimal.valueOf(0.1);

    @Override
    public BigDecimal calculate(BigDecimal betAmount, Jackpot jackpot) {
        BigDecimal initialPercentage = jackpot.getVariableContributionInitialPercentage();
        BigDecimal decayRate = jackpot.getVariableContributionDecayRate();
        BigDecimal currentPool = jackpot.getCurrentPoolValue();

        // effectivePercentage = initialPercentage - (decayRate * currentPool)
        BigDecimal decay = decayRate.multiply(currentPool);
        BigDecimal effectivePercentage = initialPercentage.subtract(decay);

        // Floor at minimum so pool always grows
        if (effectivePercentage.compareTo(MINIMUM_PERCENTAGE) < 0) {
            effectivePercentage = MINIMUM_PERCENTAGE;
        }

        BigDecimal rate = effectivePercentage.divide(BigDecimal.valueOf(100), 10, RoundingMode.HALF_UP);
        return betAmount.multiply(rate).setScale(4, RoundingMode.HALF_UP);
    }
}
