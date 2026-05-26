package com.sportygroup.jackpotservice.strategy.reward;

import com.sportygroup.jackpotservice.model.entity.Jackpot;

/**
 * Strategy interface for jackpot reward evaluation.
 * New reward types can be added by implementing this interface.
 */
public interface RewardStrategy {

    /**
     * Evaluate whether this bet wins the jackpot.
     *
     * @param jackpot the jackpot being evaluated
     * @return true if the bet wins the jackpot reward
     */
    boolean evaluate(Jackpot jackpot);
}
