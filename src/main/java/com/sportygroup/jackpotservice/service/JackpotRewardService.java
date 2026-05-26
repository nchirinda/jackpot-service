package com.sportygroup.jackpotservice.service;

import com.sportygroup.jackpotservice.exception.ContributionNotFoundException;
import com.sportygroup.jackpotservice.exception.JackpotNotFoundException;
import com.sportygroup.jackpotservice.model.dto.BetRequest;
import com.sportygroup.jackpotservice.model.dto.RewardResponse;
import com.sportygroup.jackpotservice.model.entity.Jackpot;
import com.sportygroup.jackpotservice.model.entity.JackpotContribution;
import com.sportygroup.jackpotservice.model.entity.JackpotReward;
import com.sportygroup.jackpotservice.model.enums.RewardType;
import com.sportygroup.jackpotservice.repository.JackpotContributionRepository;
import com.sportygroup.jackpotservice.repository.JackpotRepository;
import com.sportygroup.jackpotservice.repository.JackpotRewardRepository;
import com.sportygroup.jackpotservice.strategy.reward.FixedRewardStrategy;
import com.sportygroup.jackpotservice.strategy.reward.RewardStrategy;
import com.sportygroup.jackpotservice.strategy.reward.VariableRewardStrategy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Slf4j
@Service
@RequiredArgsConstructor
public class JackpotRewardService {

    private final JackpotRepository jackpotRepository;
    private final JackpotContributionRepository contributionRepository;
    private final JackpotRewardRepository rewardRepository;
    private final FixedRewardStrategy fixedRewardStrategy;
    private final VariableRewardStrategy variableRewardStrategy;

    @Transactional
    public RewardResponse evaluateReward(BetRequest betRequest) {
        // Confirm this bet has a contribution record
        contributionRepository.findByBetId(betRequest.getBetId())
                .orElseThrow(() -> new ContributionNotFoundException(betRequest.getBetId()));

        Jackpot jackpot = jackpotRepository.findById(betRequest.getJackpotId())
                .orElseThrow(() -> new JackpotNotFoundException(betRequest.getJackpotId()));

        RewardStrategy strategy = resolveStrategy(jackpot.getRewardType());
        boolean won = strategy.evaluate(jackpot);

        if (won) {
            BigDecimal rewardAmount = jackpot.getCurrentPoolValue();

            // Persist reward record
            JackpotReward reward = JackpotReward.builder()
                    .betId(betRequest.getBetId())
                    .userId(betRequest.getUserId())
                    .jackpotId(betRequest.getJackpotId())
                    .jackpotRewardAmount(rewardAmount)
                    .build();
            rewardRepository.save(reward);

            // Reset jackpot pool to initial value
            jackpot.setCurrentPoolValue(jackpot.getInitialPoolValue());
            jackpotRepository.save(jackpot);

            log.info("BET ID [{}] WON jackpot ID [{}]! Reward: {}. Pool reset to {}",
                    betRequest.getBetId(), betRequest.getJackpotId(),
                    rewardAmount, jackpot.getInitialPoolValue());

            return RewardResponse.builder()
                    .betId(betRequest.getBetId())
                    .userId(betRequest.getUserId())
                    .jackpotId(betRequest.getJackpotId())
                    .won(true)
                    .rewardAmount(rewardAmount)
                    .message("Congratulations! You won the jackpot!")
                    .build();
        }

        log.info("Bet [{}] did not win jackpot [{}]", betRequest.getBetId(), betRequest.getJackpotId());

        return RewardResponse.builder()
                .betId(betRequest.getBetId())
                .userId(betRequest.getUserId())
                .jackpotId(betRequest.getJackpotId())
                .won(false)
                .rewardAmount(BigDecimal.ZERO)
                .message("Better luck next time!")
                .build();
    }

    private RewardStrategy resolveStrategy(RewardType type) {
        return switch (type) {
            case FIXED -> fixedRewardStrategy;
            case VARIABLE -> variableRewardStrategy;
        };
    }
}
