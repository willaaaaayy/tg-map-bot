package com.willaaaaayy.tg_map_bot.controller;

import com.willaaaaayy.tg_map_bot.service.MessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/webhook")
@RequiredArgsConstructor
@Slf4j
public class TelegramWebhookController {
    private final MessageService messageService;

    @PostMapping("/telegram")
    public ResponseEntity<String> onUpdate(@RequestBody Map<String, Object> update) {
        log.debug("Received webhook update");
        try {
            messageService.handleUpdate(update);
            return ResponseEntity.ok("ok");
        } catch (Exception e) {
            log.error("Error handling webhook update", e);
            return ResponseEntity.status(500).body("error");
        }
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("ok");
    }
}

