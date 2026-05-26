package com.sportygroup.jackpotservice.controller;

import com.sportygroup.jackpotservice.model.dto.BetRequest;
import com.sportygroup.jackpotservice.model.dto.RewardResponse;
import com.sportygroup.jackpotservice.producer.BetProducer;
import com.sportygroup.jackpotservice.service.JackpotRewardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/v1/bets")
@RequiredArgsConstructor
public class BetController {

    private final BetProducer betProducer;
    private final JackpotRewardService rewardService;

    /**
     * POST /api/v1/bets/publish
     * Publishes a bet to the jackpot-bets Kafka topic.
     * The Kafka consumer picks it up and processes the pool contribution.
     */
    @PostMapping("/publish")
    public ResponseEntity<String> publishBet(@Valid @RequestBody BetRequest betRequest) {
        log.info("Received bet publish request: {}", betRequest);
        betProducer.publishBet(betRequest);
        return ResponseEntity.accepted()
                .body("Bet ID: [" + betRequest.getBetId() + "] processed successfully.");
    }

    /**
     * POST /api/v1/bets/evaluate-reward
     * Evaluates whether a contributing bet wins the jackpot reward.
     * The bet must have been published and consumed first.
     */
    @PostMapping("/evaluate-reward")
    public ResponseEntity<RewardResponse> evaluateReward(@Valid @RequestBody BetRequest betRequest) {
        log.info("Received reward evaluation request for betId={}", betRequest.getBetId());
        RewardResponse response = rewardService.evaluateReward(betRequest);
        return ResponseEntity.ok(response);
    }
}
