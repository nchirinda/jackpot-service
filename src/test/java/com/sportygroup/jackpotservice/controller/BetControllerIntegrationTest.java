package com.sportygroup.jackpotservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportygroup.jackpotservice.model.dto.BetRequest;
import com.sportygroup.jackpotservice.model.entity.Jackpot;
import com.sportygroup.jackpotservice.model.enums.ContributionType;
import com.sportygroup.jackpotservice.model.enums.RewardType;
import com.sportygroup.jackpotservice.repository.JackpotContributionRepository;
import com.sportygroup.jackpotservice.repository.JackpotRepository;
import com.sportygroup.jackpotservice.repository.JackpotRewardRepository;
import com.sportygroup.jackpotservice.service.JackpotContributionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@EmbeddedKafka(partitions = 1, topics = "jackpot-bets")
class BetControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    private JackpotRepository jackpotRepository;

    @Autowired
    private JackpotContributionRepository contributionRepository;

    @Autowired
    private JackpotRewardRepository rewardRepository;

    @Autowired
    private JackpotContributionService contributionService;

    @BeforeEach
    void setUp() {
        rewardRepository.deleteAll();
        contributionRepository.deleteAll();
        jackpotRepository.deleteAll();
    }

    // --- POST /api/v1/bets/publish ---

    @Test
    void publishBet_returnsAccepted_withValidRequest() throws Exception {
        Jackpot saved = jackpotRepository.save(buildFixedJackpot());
        UUID betId = UUID.randomUUID();

        BetRequest request = BetRequest.builder()
                .betId(betId)
                .userId(UUID.randomUUID())
                .jackpotId(saved.getId())
                .betAmount(new BigDecimal("100.00"))
                .build();

        mockMvc.perform(post("/api/v1/bets/publish")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isAccepted())
                .andExpect(content().string(containsString(betId.toString())));
    }

    @Test
    void publishBet_returns400_whenBetIdIsMissing() throws Exception {
        BetRequest request = BetRequest.builder()
                .userId(UUID.randomUUID())
                .jackpotId(UUID.randomUUID())
                .betAmount(new BigDecimal("100.00"))
                .build();

        mockMvc.perform(post("/api/v1/bets/publish")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.betId", is("Bet ID is required")));
    }

    @Test
    void publishBet_returns400_whenUserIdIsMissing() throws Exception {
        BetRequest request = BetRequest.builder()
                .betId(UUID.randomUUID())
                .jackpotId(UUID.randomUUID())
                .betAmount(new BigDecimal("100.00"))
                .build();

        mockMvc.perform(post("/api/v1/bets/publish")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.userId", is("User ID is required")));
    }

    @Test
    void publishBet_returns400_whenJackpotIdIsMissing() throws Exception {
        BetRequest request = BetRequest.builder()
                .betId(UUID.randomUUID())
                .userId(UUID.randomUUID())
                .betAmount(new BigDecimal("100.00"))
                .build(); // jackpotId intentionally omitted

        mockMvc.perform(post("/api/v1/bets/publish")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.jackpotId", is("Jackpot ID is required")));
    }

    @Test
    void publishBet_returns400_whenBetAmountIsMissing() throws Exception {
        BetRequest request = BetRequest.builder()
                .betId(UUID.randomUUID())
                .userId(UUID.randomUUID())
                .jackpotId(UUID.randomUUID())
                .build();

        mockMvc.perform(post("/api/v1/bets/publish")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.betAmount", is("Bet amount is required")));
    }

    @Test
    void publishBet_returns400_whenBetAmountIsZero() throws Exception {
        BetRequest request = BetRequest.builder()
                .betId(UUID.randomUUID())
                .userId(UUID.randomUUID())
                .jackpotId(UUID.randomUUID())
                .betAmount(new BigDecimal("0.00"))
                .build();

        mockMvc.perform(post("/api/v1/bets/publish")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.betAmount", is("Bet amount must be greater than 0")));
    }

    @Test
    void publishBet_returns400_whenAllFieldsMissing() throws Exception {
        mockMvc.perform(post("/api/v1/bets/publish")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    // --- POST /api/v1/bets/evaluate-reward ---

    @Test
    void evaluateReward_returnsRewardResponse_whenContributionExists() throws Exception {
        Jackpot saved = jackpotRepository.save(buildFixedJackpot());
        UUID jackpotId = saved.getId();
        UUID betId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        BetRequest betRequest = BetRequest.builder()
                .betId(betId)
                .userId(userId)
                .jackpotId(jackpotId)
                .betAmount(new BigDecimal("100.00"))
                .build();

        // Process contribution directly (bypassing Kafka for this test)
        contributionService.processBetContribution(betRequest);

        mockMvc.perform(post("/api/v1/bets/evaluate-reward")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(betRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.betId", is(betId.toString())))
                .andExpect(jsonPath("$.userId", is(userId.toString())))
                .andExpect(jsonPath("$.jackpotId", is(jackpotId.toString())))
                .andExpect(jsonPath("$.won").isBoolean())
                .andExpect(jsonPath("$.rewardAmount").isNumber())
                .andExpect(jsonPath("$.message").isString());
    }

    @Test
    void evaluateReward_returns404_whenNoContributionExists() throws Exception {
        Jackpot saved = jackpotRepository.save(buildFixedJackpot());
        UUID betId = UUID.randomUUID();

        BetRequest betRequest = BetRequest.builder()
                .betId(betId)
                .userId(UUID.randomUUID())
                .jackpotId(saved.getId())
                .betAmount(new BigDecimal("100.00"))
                .build();

        mockMvc.perform(post("/api/v1/bets/evaluate-reward")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(betRequest)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error", containsString(betId.toString())));
    }

    @Test
    void evaluateReward_returns400_withInvalidRequest() throws Exception {
        mockMvc.perform(post("/api/v1/bets/evaluate-reward")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    private Jackpot buildFixedJackpot() {
        return Jackpot.builder()
                .name("Test Jackpot")
                .initialPoolValue(new BigDecimal("1000.00"))
                .currentPoolValue(new BigDecimal("1000.00"))
                .contributionType(ContributionType.FIXED)
                .fixedContributionPercentage(new BigDecimal("5.00"))
                .rewardType(RewardType.FIXED)
                .fixedRewardChancePercentage(new BigDecimal("10.00"))
                .build();
    }
}
