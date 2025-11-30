package com.willaaaaayy.tg_map_bot.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
public class TelegramBotService {
    
    @Value("${telegram.bot-token:}")
    private String botToken;
    
    private final RestTemplate restTemplate;
    
    public TelegramBotService() {
        this.restTemplate = new RestTemplate();
    }
    private static final String TELEGRAM_API_URL = "https://api.telegram.org/bot";

    public void sendMessage(Long chatId, String text) {
        if (botToken == null || botToken.isEmpty()) {
            log.warn("Telegram bot token not configured, cannot send message");
            return;
        }

        try {
            String url = TELEGRAM_API_URL + botToken + "/sendMessage";
            
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("chat_id", chatId);
            requestBody.put("text", text);
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);
            
            ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);
            
            if (response.getStatusCode().is2xxSuccessful()) {
                log.debug("Message sent to chat {}", chatId);
            } else {
                log.warn("Failed to send message: {}", response.getBody());
            }
        } catch (Exception e) {
            log.error("Error sending message to Telegram", e);
        }
    }
}

