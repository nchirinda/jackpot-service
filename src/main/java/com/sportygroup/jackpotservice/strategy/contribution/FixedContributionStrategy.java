package com.sportygroup.jackpotservice.strategy.contribution;

import com.sportygroup.jackpotservice.model.entity.Jackpot;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Fixed contribution: a flat percentage of the bet amount every time.
 * e.g. 5% of every bet goes to the jackpot pool regardless of pool size.
 */
@Component
public class FixedContributionStrategy implements ContributionStrategy {

    @Override
    public BigDecimal calculate(BigDecimal betAmount, Jackpot jackpot) {
        BigDecimal percentage = jackpot.getFixedContributionPercentage()
                .divide(BigDecimal.valueOf(100), 10, RoundingMode.HALF_UP);
        return betAmount.multiply(percentage).setScale(4, RoundingMode.HALF_UP);
    }
}
