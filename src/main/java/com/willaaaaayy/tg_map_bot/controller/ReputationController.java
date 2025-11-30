package com.willaaaaayy.tg_map_bot.controller;

import com.willaaaaayy.tg_map_bot.model.Reputation;
import com.willaaaaayy.tg_map_bot.service.ReputationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ReputationController {
    private final ReputationService reputationService;

    @GetMapping("/reputation/{userId}")
    public ResponseEntity<Reputation> getReputation(@PathVariable Long userId) {
        Optional<Reputation> reputation = reputationService.getReputation(userId);
        return reputation.map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/reputation/top")
    public ResponseEntity<List<Reputation>> getTopUsers(@RequestParam(defaultValue = "10") int limit) {
        List<Reputation> topUsers = reputationService.getTopUsers(limit);
        return ResponseEntity.ok(topUsers);
    }

    @GetMapping("/reputation/top/markers")
    public ResponseEntity<List<Reputation>> getTopByMarkers(@RequestParam(defaultValue = "10") int limit) {
        List<Reputation> topUsers = reputationService.getTopByMarkers(limit);
        return ResponseEntity.ok(topUsers);
    }
}

