package com.sportygroup.jackpotservice.model.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BetRequest {

    @NotNull(message = "Bet ID is required")
    private UUID betId;

    @NotNull(message = "User ID is required")
    private UUID userId;

    @NotNull(message = "Jackpot ID is required")
    private UUID jackpotId;

    @NotNull(message = "Bet amount is required")
    @DecimalMin(value = "0.01", message = "Bet amount must be greater than 0")
    private BigDecimal betAmount;
}
