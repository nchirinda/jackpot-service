package com.sportygroup.jackpotservice.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportygroup.jackpotservice.model.dto.BetRequest;
import com.sportygroup.jackpotservice.model.entity.Jackpot;
import com.sportygroup.jackpotservice.model.entity.JackpotContribution;
import com.sportygroup.jackpotservice.model.enums.ContributionType;
import com.sportygroup.jackpotservice.model.enums.RewardType;
import com.sportygroup.jackpotservice.repository.JackpotContributionRepository;
import com.sportygroup.jackpotservice.repository.JackpotRepository;
import com.sportygroup.jackpotservice.repository.JackpotRewardRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end integration test:
 * Publish bet via REST -> Kafka producer -> Kafka consumer -> DB contribution record.
 */
@SpringBootTest
@AutoConfigureMockMvc
@EmbeddedKafka(partitions = 1, topics = "jackpot-bets")
class BetKafkaIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    private JackpotRepository jackpotRepository;

    @Autowired
    private JackpotContributionRepository contributionRepository;

    @Autowired
    private JackpotRewardRepository rewardRepository;

    @BeforeEach
    void setUp() {
        rewardRepository.deleteAll();
        contributionRepository.deleteAll();
        jackpotRepository.deleteAll();
    }

    @Test
    void publishBet_isConsumedAndProcessed_fixedContribution() throws Exception {
        // Arrange: seed a fixed-contribution jackpot (5% contribution, pool starts at 1000)
        Jackpot saved = jackpotRepository.save(Jackpot.builder()
                .name("Kafka Test Jackpot")
                .initialPoolValue(new BigDecimal("1000.0000"))
                .currentPoolValue(new BigDecimal("1000.0000"))
                .contributionType(ContributionType.FIXED)
                .fixedContributionPercentage(new BigDecimal("5.00"))
                .rewardType(RewardType.FIXED)
                .fixedRewardChancePercentage(new BigDecimal("10.00"))
                .build());
        UUID jackpotId = saved.getId();

        UUID betId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        BetRequest request = BetRequest.builder()
                .betId(betId)
                .userId(userId)
                .jackpotId(jackpotId)
                .betAmount(new BigDecimal("200.00"))
                .build();

        // Act: publish via REST endpoint
        mockMvc.perform(post("/api/v1/bets/publish")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isAccepted());

        // Assert: wait for Kafka consumer to process the bet and create a contribution record
        await().atMost(10, TimeUnit.SECONDS).untilAsserted(() -> {
            Optional<JackpotContribution> contribution = contributionRepository.findByBetId(betId);
            assertThat(contribution).isPresent();

            JackpotContribution record = contribution.get();
            assertThat(record.getBetId()).isEqualTo(betId);
            assertThat(record.getUserId()).isEqualTo(userId);
            assertThat(record.getJackpotId()).isEqualTo(jackpotId);
            assertThat(record.getStakeAmount()).isEqualByComparingTo(new BigDecimal("200.00"));

            // 5% of 200 = 10.00
            BigDecimal expectedContribution = new BigDecimal("10.0000");
            assertThat(record.getContributionAmount()).isEqualByComparingTo(expectedContribution);

            // Pool should be 1000 + 10 = 1010
            BigDecimal expectedPool = new BigDecimal("1010.0000");
            assertThat(record.getCurrentJackpotAmount()).isEqualByComparingTo(expectedPool);

            assertThat(record.getCreatedAtDate()).isNotNull();
        });

        // Also verify the jackpot entity pool was updated
        Jackpot updatedJackpot = jackpotRepository.findById(jackpotId).orElseThrow();
        assertThat(updatedJackpot.getCurrentPoolValue()).isEqualByComparingTo(new BigDecimal("1010.0000"));
    }

    @Test
    void publishBet_isConsumedAndProcessed_variableContribution() throws Exception {
        // Arrange: variable-contribution jackpot
        // initialPercentage=10%, decayRate=0.001, currentPool=500
        // effectivePercentage = 10 - (0.001 * 500) = 10 - 0.5 = 9.5%
        Jackpot savedVar = jackpotRepository.save(Jackpot.builder()
                .name("Variable Kafka Jackpot")
                .initialPoolValue(new BigDecimal("500.0000"))
                .currentPoolValue(new BigDecimal("500.0000"))
                .contributionType(ContributionType.VARIABLE)
                .variableContributionInitialPercentage(new BigDecimal("10.00"))
                .variableContributionDecayRate(new BigDecimal("0.001"))
                .rewardType(RewardType.VARIABLE)
                .variableRewardInitialChancePercentage(new BigDecimal("2.00"))
                .variableRewardPoolLimit(new BigDecimal("10000.0000"))
                .build());
        UUID varJackpotId = savedVar.getId();

        UUID varBetId = UUID.randomUUID();
        BetRequest request = BetRequest.builder()
                .betId(varBetId)
                .userId(UUID.randomUUID())
                .jackpotId(varJackpotId)
                .betAmount(new BigDecimal("100.00"))
                .build();

        // Act
        mockMvc.perform(post("/api/v1/bets/publish")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isAccepted());

        // Assert
        await().atMost(10, TimeUnit.SECONDS).untilAsserted(() -> {
            Optional<JackpotContribution> contribution = contributionRepository.findByBetId(varBetId);
            assertThat(contribution).isPresent();

            JackpotContribution record = contribution.get();
            // effectivePercentage = 10 - (0.001 * 500) = 9.5%
            // contribution = 100 * 0.095 = 9.5000
            BigDecimal expectedContribution = new BigDecimal("100.00")
                    .multiply(new BigDecimal("9.5").divide(BigDecimal.valueOf(100), 10, RoundingMode.HALF_UP))
                    .setScale(4, RoundingMode.HALF_UP);
            assertThat(record.getContributionAmount()).isEqualByComparingTo(expectedContribution);

            // Pool: 500 + 9.5 = 509.5
            BigDecimal expectedPool = new BigDecimal("500.0000").add(expectedContribution);
            assertThat(record.getCurrentJackpotAmount()).isEqualByComparingTo(expectedPool);
        });
    }

    @Test
    void publishMultipleBets_allConsumedAndProcessed() throws Exception {
        // Arrange
        Jackpot savedMulti = jackpotRepository.save(Jackpot.builder()
                .name("Multi-Bet Jackpot")
                .initialPoolValue(new BigDecimal("1000.0000"))
                .currentPoolValue(new BigDecimal("1000.0000"))
                .contributionType(ContributionType.FIXED)
                .fixedContributionPercentage(new BigDecimal("5.00"))
                .rewardType(RewardType.FIXED)
                .fixedRewardChancePercentage(new BigDecimal("10.00"))
                .build());
        UUID multiJackpotId = savedMulti.getId();

        // Act: publish 3 bets
        List<UUID> multiBetIds = List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
        for (int i = 0; i < 3; i++) {
            BetRequest request = BetRequest.builder()
                    .betId(multiBetIds.get(i))
                    .userId(UUID.randomUUID())
                    .jackpotId(multiJackpotId)
                    .betAmount(new BigDecimal("100.00"))
                    .build();

            mockMvc.perform(post("/api/v1/bets/publish")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isAccepted());
        }

        // Assert: all 3 contributions eventually created
        await().atMost(15, TimeUnit.SECONDS).untilAsserted(() -> {
            assertThat(contributionRepository.findByBetId(multiBetIds.get(0))).isPresent();
            assertThat(contributionRepository.findByBetId(multiBetIds.get(1))).isPresent();
            assertThat(contributionRepository.findByBetId(multiBetIds.get(2))).isPresent();
        });

        // Each bet contributes 5% of 100 = 5. Total = 15. Pool = 1000 + 15 = 1015
        Jackpot updatedJackpot = jackpotRepository.findById(multiJackpotId).orElseThrow();
        assertThat(updatedJackpot.getCurrentPoolValue()).isEqualByComparingTo(new BigDecimal("1015.0000"));
    }
}
