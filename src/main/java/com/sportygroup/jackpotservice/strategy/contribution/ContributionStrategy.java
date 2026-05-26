package com.sportygroup.jackpotservice.strategy.contribution;

import com.sportygroup.jackpotservice.model.entity.Jackpot;

import java.math.BigDecimal;

/**
 * Strategy interface for jackpot contribution calculation.
 * New contribution types can be added by implementing this interface.
 */
public interface ContributionStrategy {

    /**
     * Calculate the contribution amount from a bet.
     *
     * @param betAmount the amount wagered
     * @param jackpot   the jackpot being contributed to
     * @return the amount to add to the jackpot pool
     */
    BigDecimal calculate(BigDecimal betAmount, Jackpot jackpot);
}
