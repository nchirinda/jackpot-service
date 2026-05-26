package com.sportygroup.jackpotservice.controller;

import com.sportygroup.jackpotservice.model.dto.JackpotResponse;
import com.sportygroup.jackpotservice.service.JackpotService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/jackpots")
@RequiredArgsConstructor
public class JackpotController {

    private final JackpotService jackpotService;

    /**
     * GET /api/v1/jackpots
     * Returns all available jackpots.
     */
    @GetMapping
    public ResponseEntity<List<JackpotResponse>> getAvailableJackpots() {
        log.info("Fetching all available jackpots");
        List<JackpotResponse> jackpots = jackpotService.getAvailableJackpots();
        return ResponseEntity.ok(jackpots);
    }

    /**
     * GET /api/v1/jackpots/{jackpotId}
     * Returns a single jackpot by its ID.
     */
    @GetMapping("/{jackpotId}")
    public ResponseEntity<JackpotResponse> getJackpotById(@PathVariable UUID jackpotId) {
        log.info("Fetching jackpot with ID: {}", jackpotId);
        JackpotResponse jackpot = jackpotService.getJackpotById(jackpotId);
        return ResponseEntity.ok(jackpot);
    }
}
