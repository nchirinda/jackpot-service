package com.sportygroup.jackpotservice.producer;

import com.sportygroup.jackpotservice.model.dto.BetRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class BetProducer {

    private final KafkaTemplate<String, BetRequest> kafkaTemplate;

    @Value("${kafka.topics.jackpot-bets}")
    private String jackpotBetsTopic;

    public void publishBet(BetRequest betRequest) {
        log.info("Publishing bet to topic [{}]: {}", jackpotBetsTopic, betRequest);

        CompletableFuture<SendResult<String, BetRequest>> future =
                kafkaTemplate.send(jackpotBetsTopic, betRequest.getBetId().toString(), betRequest);

        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to publish bet ID: [{}] to Kafka: {}", betRequest.getBetId(), ex.getMessage());
            } else {
                log.info("Bet ID: [{}] published successfully to Kafka partition [{}] with offset [{}]",
                        betRequest.getBetId(),
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            }
        });
    }
}
