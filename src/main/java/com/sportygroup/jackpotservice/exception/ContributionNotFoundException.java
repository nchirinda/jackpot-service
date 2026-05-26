package com.sportygroup.jackpotservice.exception;

import java.util.UUID;

public class ContributionNotFoundException extends RuntimeException {

    public ContributionNotFoundException(UUID betId) {
        super("No contribution found for betId: " + betId + ". Bet must be published first.");
    }
}
