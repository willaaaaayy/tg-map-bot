package com.willaaaaayy.tg_map_bot.service;

import com.willaaaaayy.tg_map_bot.model.Marker;
import com.willaaaaayy.tg_map_bot.repository.MarkerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class MessageService {
    private final MarkerRepository markerRepository;
    private final RulesService rulesService;

    public void handleUpdate(Map<String, Object> update) {
        try {
            Map<String, Object> message = (Map<String, Object>) update.get("message");
            if (message == null) {
                log.debug("Update does not contain message");
                return;
            }

            String text = (String) message.get("text");
            if (text == null || text.trim().isEmpty()) {
                log.debug("Message does not contain text");
                return;
            }

            log.info("Processing message: {}", text);

            // Простая проверка: есть ли ключевое слово из списка
            String lowerText = text.toLowerCase();
            
            // Получаем правила из сервиса
            Map<String, Object> aliases = rulesService.getAliases();
            
            for (Map.Entry<String, Object> entry : aliases.entrySet()) {
                String alias = entry.getKey();
                if (lowerText.contains(alias.toLowerCase())) {
                    log.info("Found alias '{}' in message", alias);
                    
                    @SuppressWarnings("unchecked")
                    Map<String, Object> aliasConfig = (Map<String, Object>) entry.getValue();
                    
                    @SuppressWarnings("unchecked")
                    java.util.List<Number> coords = (java.util.List<Number>) aliasConfig.get("coords");
                    
                    if (coords != null && coords.size() >= 2) {
                        Marker marker = Marker.builder()
                                .label(alias)
                                .lat(coords.get(0).doubleValue())
                                .lng(coords.get(1).doubleValue())
                                .status(extractStatus(lowerText))
                                .note(extractNote(lowerText))
                                .reporterUserId(extractUserId(message))
                                .telegramMessageId(extractMessageId(message))
                                .firstSeen(Instant.now())
                                .lastSeen(Instant.now())
                                .build();
                        
                        markerRepository.save(marker);
                        log.info("Saved marker: {}", marker);
                    }
                    break; // Обрабатываем только первое совпадение
                }
            }
        } catch (Exception e) {
            log.error("Error processing update", e);
        }
    }

    private String extractStatus(String text) {
        // Используем паттерны из rules.json для извлечения статуса
        List<Map<String, Object>> patterns = rulesService.getPatterns();
        
        for (Map<String, Object> pattern : patterns) {
            String attribute = (String) pattern.get("attribute");
            if (!"status".equals(attribute)) {
                continue;
            }
            
            String regex = (String) pattern.get("regex");
            if (regex == null) {
                continue;
            }
            
            try {
                java.util.regex.Pattern compiledPattern = java.util.regex.Pattern.compile(regex, 
                    java.util.regex.Pattern.CASE_INSENSITIVE);
                java.util.regex.Matcher matcher = compiledPattern.matcher(text);
                
                if (matcher.find()) {
                    String value = (String) pattern.get("value");
                    if (value != null) {
                        log.debug("Status pattern matched: {} -> {}", regex, value);
                        return value;
                    }
                }
            } catch (Exception e) {
                log.warn("Error applying status pattern: {}", regex, e);
            }
        }
        
        // Если ни один паттерн не совпал, возвращаем unknown
        return "unknown";
    }

    private String extractNote(String text) {
        // Используем паттерны из rules.json для извлечения заметок
        List<Map<String, Object>> patterns = rulesService.getPatterns();
        
        for (Map<String, Object> pattern : patterns) {
            String attribute = (String) pattern.get("attribute");
            if (!"note".equals(attribute)) {
                continue;
            }
            
            String regex = (String) pattern.get("regex");
            if (regex == null) {
                continue;
            }
            
            try {
                java.util.regex.Pattern compiledPattern = java.util.regex.Pattern.compile(regex, 
                    java.util.regex.Pattern.CASE_INSENSITIVE);
                java.util.regex.Matcher matcher = compiledPattern.matcher(text);
                
                if (matcher.find()) {
                    // Для заметок возвращаем найденный текст
                    String note = matcher.group(0);
                    log.debug("Note pattern matched: {} -> {}", regex, note);
                    return note;
                }
            } catch (Exception e) {
                log.warn("Error applying note pattern: {}", regex, e);
            }
        }
        
        // Если ни один паттерн не совпал, возвращаем null
        return null;
    }

    @SuppressWarnings("unchecked")
    private Long extractUserId(Map<String, Object> message) {
        try {
            Map<String, Object> from = (Map<String, Object>) message.get("from");
            if (from != null) {
                Object id = from.get("id");
                if (id instanceof Integer) {
                    return ((Integer) id).longValue();
                } else if (id instanceof Long) {
                    return (Long) id;
                }
            }
        } catch (Exception e) {
            log.warn("Could not extract user ID", e);
        }
        return null;
    }

    private Long extractMessageId(Map<String, Object> message) {
        try {
            Object messageId = message.get("message_id");
            if (messageId instanceof Integer) {
                return ((Integer) messageId).longValue();
            } else if (messageId instanceof Long) {
                return (Long) messageId;
            }
        } catch (Exception e) {
            log.warn("Could not extract message ID", e);
        }
        return null;
    }
}

