package com.sportygroup.jackpotservice.controller;

import com.sportygroup.jackpotservice.model.entity.Jackpot;
import com.sportygroup.jackpotservice.model.enums.ContributionType;
import com.sportygroup.jackpotservice.model.enums.RewardType;
import com.sportygroup.jackpotservice.repository.JackpotRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@EmbeddedKafka(partitions = 1, topics = "jackpot-bets")
class JackpotControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JackpotRepository jackpotRepository;

    @BeforeEach
    void setUp() {
        jackpotRepository.deleteAll();
    }

    @Test
    void getAvailableJackpots_returnsEmptyList_whenNoJackpotsExist() throws Exception {
        mockMvc.perform(get("/api/v1/jackpots"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void getAvailableJackpots_returnsAllJackpots() throws Exception {
        jackpotRepository.save(buildFixedJackpot("Daily Jackpot"));
        jackpotRepository.save(buildFixedJackpot("Weekly Jackpot"));

        mockMvc.perform(get("/api/v1/jackpots"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].jackpotId").isString())
                .andExpect(jsonPath("$[0].name", is("Daily Jackpot")))
                .andExpect(jsonPath("$[1].jackpotId").isString())
                .andExpect(jsonPath("$[1].name", is("Weekly Jackpot")));
    }

    @Test
    void getAvailableJackpots_doesNotExposeInternalFields() throws Exception {
        jackpotRepository.save(buildFixedJackpot("Daily Jackpot"));

        mockMvc.perform(get("/api/v1/jackpots"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].currentPoolValue").doesNotExist())
                .andExpect(jsonPath("$[0].contributionType").doesNotExist())
                .andExpect(jsonPath("$[0].rewardType").doesNotExist())
                .andExpect(jsonPath("$[0].fixedContributionPercentage").doesNotExist())
                .andExpect(jsonPath("$[0].fixedRewardChancePercentage").doesNotExist())
                .andExpect(jsonPath("$[0].initialPoolValue").doesNotExist());
    }

    @Test
    void getJackpotById_returnsJackpot_whenExists() throws Exception {
        Jackpot saved = jackpotRepository.save(buildFixedJackpot("Daily Jackpot"));
        UUID id = saved.getId();

        mockMvc.perform(get("/api/v1/jackpots/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jackpotId", is(id.toString())))
                .andExpect(jsonPath("$.name", is("Daily Jackpot")));
    }

    @Test
    void getJackpotById_returns404_whenNotFound() throws Exception {
        UUID randomId = UUID.randomUUID();
        mockMvc.perform(get("/api/v1/jackpots/" + randomId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error", containsString(randomId.toString())));
    }

    @Test
    void getAvailableJackpots_returnsSingleJackpot() throws Exception {
        jackpotRepository.save(buildFixedJackpot("Only Jackpot"));

        mockMvc.perform(get("/api/v1/jackpots"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].jackpotId").isString())
                .andExpect(jsonPath("$[0].name", is("Only Jackpot")));
    }

    private Jackpot buildFixedJackpot(String name) {
        return Jackpot.builder()
                .name(name)
                .initialPoolValue(new BigDecimal("1000.00"))
                .currentPoolValue(new BigDecimal("1000.00"))
                .contributionType(ContributionType.FIXED)
                .fixedContributionPercentage(new BigDecimal("5.00"))
                .rewardType(RewardType.FIXED)
                .fixedRewardChancePercentage(new BigDecimal("10.00"))
                .build();
    }
}
