package com.sportygroup.jackpotservice.exception;

import java.util.UUID;

public class JackpotNotFoundException extends RuntimeException {

    public JackpotNotFoundException(UUID jackpotId) {
        super("No jackpot found with ID: " + jackpotId);
    }
}
