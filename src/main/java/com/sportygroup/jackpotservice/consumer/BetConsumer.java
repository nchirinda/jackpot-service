package com.sportygroup.jackpotservice.consumer;

import com.sportygroup.jackpotservice.model.dto.BetRequest;
import com.sportygroup.jackpotservice.service.JackpotContributionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class BetConsumer {

    private final JackpotContributionService contributionService;

    @KafkaListener(
            topics = "${kafka.topics.jackpot-bets}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void consume(@Payload BetRequest betRequest) {
        log.info("Received bet from Kafka: betId={}, userId={}, jackpotId={}, amount={}",
                betRequest.getBetId(),
                betRequest.getUserId(),
                betRequest.getJackpotId(),
                betRequest.getBetAmount());

        try {
            contributionService.processBetContribution(betRequest);
        } catch (Exception e) {
            log.error("Error processing bet contribution for betId={}: {}", betRequest.getBetId(), e.getMessage());
        }
    }
}
