package com.sportygroup.jackpotservice.service;

import com.sportygroup.jackpotservice.exception.JackpotNotFoundException;
import com.sportygroup.jackpotservice.model.dto.BetRequest;
import com.sportygroup.jackpotservice.model.entity.Jackpot;
import com.sportygroup.jackpotservice.model.entity.JackpotContribution;
import com.sportygroup.jackpotservice.model.enums.ContributionType;
import com.sportygroup.jackpotservice.repository.JackpotContributionRepository;
import com.sportygroup.jackpotservice.repository.JackpotRepository;
import com.sportygroup.jackpotservice.strategy.contribution.ContributionStrategy;
import com.sportygroup.jackpotservice.strategy.contribution.FixedContributionStrategy;
import com.sportygroup.jackpotservice.strategy.contribution.VariableContributionStrategy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Slf4j
@Service
@RequiredArgsConstructor
public class JackpotContributionService {

    private final JackpotRepository jackpotRepository;
    private final JackpotContributionRepository contributionRepository;
    private final FixedContributionStrategy fixedContributionStrategy;
    private final VariableContributionStrategy variableContributionStrategy;

    @Transactional
    public void processBetContribution(BetRequest betRequest) {
        Jackpot jackpot = jackpotRepository.findById(betRequest.getJackpotId())
                .orElseThrow(() -> new JackpotNotFoundException(betRequest.getJackpotId()));

        ContributionStrategy strategy = resolveStrategy(jackpot.getContributionType());
        BigDecimal contributionAmount = strategy.calculate(betRequest.getBetAmount(), jackpot);

        // Update jackpot pool
        BigDecimal newPoolValue = jackpot.getCurrentPoolValue().add(contributionAmount);
        jackpot.setCurrentPoolValue(newPoolValue);
        jackpotRepository.save(jackpot);

        // Persist contribution record
        JackpotContribution contribution = JackpotContribution.builder()
                .betId(betRequest.getBetId())
                .userId(betRequest.getUserId())
                .jackpotId(betRequest.getJackpotId())
                .stakeAmount(betRequest.getBetAmount())
                .contributionAmount(contributionAmount)
                .currentJackpotAmount(newPoolValue)
                .build();

        contributionRepository.save(contribution);

        log.info("Bet ID [{}] contributed {} to jackpot ID [{}]. New pool value: {}",
                betRequest.getBetId(), contributionAmount, betRequest.getJackpotId(), newPoolValue);
    }

    private ContributionStrategy resolveStrategy(ContributionType type) {
        return switch (type) {
            case FIXED -> fixedContributionStrategy;
            case VARIABLE -> variableContributionStrategy;
        };
    }
}
