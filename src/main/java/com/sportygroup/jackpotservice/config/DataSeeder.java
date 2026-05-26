package com.sportygroup.jackpotservice.config;

import com.sportygroup.jackpotservice.model.entity.Jackpot;
import com.sportygroup.jackpotservice.model.enums.ContributionType;
import com.sportygroup.jackpotservice.model.enums.RewardType;
import com.sportygroup.jackpotservice.repository.JackpotRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class DataSeeder {

    private final JackpotRepository jackpotRepository;

    @Bean
    @ConditionalOnProperty(name = "jackpot.seed.enabled", havingValue = "true")
    public CommandLineRunner seedJackpots() {
        return args -> {
            if (jackpotRepository.count() > 0) return;

            // Jackpot 1 — Fixed contribution, Fixed reward
            Jackpot fixedJackpot = Jackpot.builder()
                    .name("Daily Fixed Jackpot")
                    .initialPoolValue(new BigDecimal("1000.00"))
                    .currentPoolValue(new BigDecimal("1000.00"))
                    .contributionType(ContributionType.FIXED)
                    .fixedContributionPercentage(new BigDecimal("5.00"))   // 5% of every bet
                    .rewardType(RewardType.FIXED)
                    .fixedRewardChancePercentage(new BigDecimal("10.00"))  // 10% chance to win
                    .build();

            // Jackpot 2 — Variable contribution, Variable reward
            Jackpot variableJackpot = Jackpot.builder()
                    .name("Mega Variable Jackpot")
                    .initialPoolValue(new BigDecimal("500.00"))
                    .currentPoolValue(new BigDecimal("500.00"))
                    .contributionType(ContributionType.VARIABLE)
                    .variableContributionInitialPercentage(new BigDecimal("10.00"))  // starts at 10%
                    .variableContributionDecayRate(new BigDecimal("0.001"))           // decays as pool grows
                    .rewardType(RewardType.VARIABLE)
                    .variableRewardInitialChancePercentage(new BigDecimal("2.00"))   // starts at 2% chance
                    .variableRewardPoolLimit(new BigDecimal("10000.00"))             // 100% chance at 10000
                    .build();

            jackpotRepository.save(fixedJackpot);
            jackpotRepository.save(variableJackpot);

            log.info("Seeded 2 jackpots: {} and {}", fixedJackpot.getId(), variableJackpot.getId());
        };
    }
}
