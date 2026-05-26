package com.sportygroup.jackpotservice.service;

import com.sportygroup.jackpotservice.exception.JackpotNotFoundException;
import com.sportygroup.jackpotservice.model.dto.JackpotResponse;
import com.sportygroup.jackpotservice.model.entity.Jackpot;
import com.sportygroup.jackpotservice.repository.JackpotRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class JackpotService {

    private final JackpotRepository jackpotRepository;

    public List<JackpotResponse> getAvailableJackpots() {
        return jackpotRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public JackpotResponse getJackpotById(UUID jackpotId) {
        Jackpot jackpot = jackpotRepository.findById(jackpotId)
                .orElseThrow(() -> new JackpotNotFoundException(jackpotId));
        return toResponse(jackpot);
    }

    private JackpotResponse toResponse(Jackpot jackpot) {
        return JackpotResponse.builder()
                .jackpotId(jackpot.getId())
                .name(jackpot.getName())
                .build();
    }
}
