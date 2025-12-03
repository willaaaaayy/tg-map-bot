package com.willaaaaayy.tg_map_bot.service;

import com.willaaaaayy.tg_map_bot.model.Marker;
import com.willaaaaayy.tg_map_bot.repository.MarkerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.willaaaaayy.tg_map_bot.service.GeocodingService.GeocodeResult;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class MessageService {
    private final MarkerRepository markerRepository;
    private final RulesService rulesService;
    private final GeocodingService geocodingService;
    private final CityService cityService;
    private final TelegramBotService telegramBotService;
    private final com.willaaaaayy.tg_map_bot.repository.LearnedLocationRepository learnedLocationRepository;
    private final ReputationService reputationService;
    
    @org.springframework.beans.factory.annotation.Value("${telegram.map-url:http://localhost:8080/map.html}")
    private String mapUrl;

    @Transactional
    public void handleUpdate(Map<String, Object> update) {
        try {
            Map<String, Object> message = (Map<String, Object>) update.get("message");
            if (message == null) {
                log.debug("Update does not contain message");
                return;
            }

            Long userId = extractUserId(message);
            Long chatId = extractChatId(message);
            String chatType = extractChatType(message);
            
            log.debug("Processing update: chat_type={}, user_id={}, chat_id={}", chatType, userId, chatId);

            // 1. Обработка геолокации (location)
            Map<String, Object> location = extractLocation(message);
            if (location != null) {
                handleLocationMessage(message, location, userId, chatId);
                return;
            }

            // 2. Обработка reply на сообщение (обучение и репутация)
            Map<String, Object> replyTo = extractReplyTo(message);
            if (replyTo != null) {
                String text = (String) message.get("text");
                if (text != null && !text.trim().isEmpty()) {
                    // Проверяем на "спасибо" для репутации
                    if (isThanksMessage(text)) {
                        Long repliedUserId = extractUserId(replyTo);
                        if (repliedUserId != null && !repliedUserId.equals(userId)) {
                            handleThanksReply(repliedUserId, userId, chatId, replyTo);
                        }
                    }
                    
                    // Обработка обучения (геолокация в исходном сообщении)
                    Map<String, Object> repliedLocation = extractLocation(replyTo);
                    if (repliedLocation != null) {
                        handleLearningFromReply(text, repliedLocation, userId, chatId, message);
                        return;
                    }
                }
            }

            // 3. Обработка текстовых сообщений
            String text = (String) message.get("text");
            if (text == null || text.trim().isEmpty()) {
                log.debug("Message does not contain text or location");
                return;
            }

            log.info("Processing message from user {} in {}: {}", userId, chatType, text);

            String lowerText = text.toLowerCase().trim();

            // Обработка команд
            if (lowerText.startsWith("/")) {
                handleCommand(text, userId, chatId, message);
                return;
            }

            // Обработка обычных сообщений (адреса, алиасы)
            handleLocationMessage(text, lowerText, userId, message);
            
        } catch (Exception e) {
            log.error("Error processing update", e);
        }
    }

    @Transactional(readOnly = true)
    private void handleCommand(String text, Long userId, Long chatId, Map<String, Object> message) {
        String[] parts = text.split("\\s+", 2);
        String command = parts[0].toLowerCase();
        String args = parts.length > 1 ? parts[1] : "";

        switch (command) {
            case "/start":
                telegramBotService.sendMessage(chatId, 
                    "👋 Привет! Я бот для отметки мест на карте.\n\n" +
                    "📝 Отправьте адрес или название места, и я добавлю метку.\n" +
                    "🏙️ Используйте /city чтобы выбрать город.\n" +
                    "❓ Используйте /help для справки.");
                break;
                
            case "/help":
                telegramBotService.sendMessage(chatId,
                    "📖 Справка по командам:\n\n" +
                    "/start - Начать работу\n" +
                    "/map - Открыть карту маркеров\n" +
                    "/city [название] - Выбрать город\n" +
                    "/cities - Список доступных городов\n" +
                    "/reputation - Ваша репутация\n" +
                    "/top - Топ пользователей\n" +
                    "/help - Эта справка\n\n" +
                    "💡 Просто отправьте адрес или название места, чтобы добавить метку!\n" +
                    "📍 Или отправьте геолокацию для точного указания места.\n" +
                    "🙏 Отвечайте 'спасибо' на сообщения, чтобы повысить репутацию автора!");
                break;
                
            case "/city":
                if (args.isEmpty()) {
                    // Показываем текущий город или список городов
                    cityService.getUserCity(userId).ifPresentOrElse(
                        city -> {
                            // Загружаем имя города в рамках транзакции
                            String cityName = city.getName();
                            telegramBotService.sendMessage(chatId, 
                                "🏙️ Ваш текущий город: " + cityName + "\n" +
                                "Используйте /city [название] чтобы изменить.");
                        },
                        () -> {
                            List<com.willaaaaayy.tg_map_bot.model.City> cities = cityService.getActiveCities();
                            StringBuilder msg = new StringBuilder("🏙️ Доступные города:\n");
                            for (int i = 0; i < cities.size(); i++) {
                                // Загружаем имя города в рамках транзакции
                                String cityName = cities.get(i).getName();
                                msg.append(String.format("%d. %s\n", i + 1, cityName));
                            }
                            msg.append("\nИспользуйте /city [название] чтобы выбрать.");
                            telegramBotService.sendMessage(chatId, msg.toString());
                        }
                    );
                } else {
                    // Устанавливаем город
                    cityService.getCityByName(args.trim()).ifPresentOrElse(
                        city -> {
                            cityService.setUserCity(userId, city.getId());
                            // Загружаем имя города в рамках транзакции
                            String cityName = city.getName();
                            telegramBotService.sendMessage(chatId, 
                                "✅ Город установлен: " + cityName);
                        },
                        () -> telegramBotService.sendMessage(chatId, 
                            "❌ Город не найден. Используйте /cities чтобы увидеть список.")
                    );
                }
                break;
                
            case "/cities":
                List<com.willaaaaayy.tg_map_bot.model.City> cities = cityService.getActiveCities();
                StringBuilder msg = new StringBuilder("🏙️ Доступные города:\n\n");
                for (com.willaaaaayy.tg_map_bot.model.City city : cities) {
                    msg.append("• ").append(city.getName()).append("\n");
                }
                msg.append("\nИспользуйте /city [название] чтобы выбрать.");
                telegramBotService.sendMessage(chatId, msg.toString());
                break;
                
            case "/map":
                // Отправляем ссылку на карту
                // В продакшене нужно будет заменить на реальный URL
                String mapUrl = getMapUrl();
                telegramBotService.sendMessage(chatId, 
                    "🗺️ Карта маркеров:\n\n" + mapUrl + "\n\n" +
                    "На карте отображаются все добавленные маркеры.");
                break;
                
            case "/reputation":
                handleReputationCommand(userId, chatId);
                break;
                
            case "/top":
                handleTopCommand(chatId);
                break;
                
            default:
                telegramBotService.sendMessage(chatId, 
                    "❓ Неизвестная команда. Используйте /help для справки.");
        }
    }

    @Transactional
    private void handleLocationMessage(String text, String lowerText, Long userId, Map<String, Object> message) {
        // Пытаемся найти координаты через геокодирование
        Optional<GeocodingService.GeocodeResult> geocodeResult = geocodingService.geocode(text, userId);
        
        if (geocodeResult.isPresent()) {
            GeocodingService.GeocodeResult result = geocodeResult.get();
            
            Marker marker = Marker.builder()
                    .label(result.getLabel())
                    .lat(result.getLat())
                    .lng(result.getLng())
                    .status(extractStatus(lowerText))
                    .note(extractNote(lowerText))
                    .reporterUserId(userId)
                    .telegramMessageId(extractMessageId(message))
                    .city(result.getCity())
                    .firstSeen(Instant.now())
                    .lastSeen(Instant.now())
                    .build();
            
            markerRepository.save(marker);
            log.info("Saved marker: {} (source: {})", marker, result.getSource());
            
            // Увеличиваем счетчик маркеров пользователя
            if (userId != null) {
                reputationService.incrementMarkersCount(userId);
            }
            
            // Отправляем подтверждение пользователю
            Long chatId = extractChatId(message);
            if (chatId != null) {
                // Получаем имя города безопасно (может быть null или lazy)
                String cityName = null;
                try {
                    if (result.getCity() != null) {
                        cityName = result.getCity().getName();
                    }
                } catch (Exception e) {
                    log.debug("Could not get city name (lazy loading issue): {}", e.getMessage());
                }
                
                String messageText = "✅ Метка добавлена: " + result.getLabel();
                if (cityName != null) {
                    messageText += " (" + cityName + ")";
                }
                telegramBotService.sendMessage(chatId, messageText);
            }
        } else {
            log.debug("Could not geocode message: {}", text);
            Long chatId = extractChatId(message);
            if (chatId != null) {
                telegramBotService.sendMessage(chatId, 
                    "❓ Не удалось определить местоположение. " +
                    "Попробуйте указать адрес более подробно или выберите город через /city");
            }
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

    @SuppressWarnings("unchecked")
    private Long extractChatId(Map<String, Object> message) {
        try {
            Map<String, Object> chat = (Map<String, Object>) message.get("chat");
            if (chat != null) {
                Object id = chat.get("id");
                if (id instanceof Integer) {
                    return ((Integer) id).longValue();
                } else if (id instanceof Long) {
                    return (Long) id;
                }
            }
        } catch (Exception e) {
            log.warn("Could not extract chat ID", e);
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private String extractChatType(Map<String, Object> message) {
        try {
            Map<String, Object> chat = (Map<String, Object>) message.get("chat");
            if (chat != null) {
                return (String) chat.get("type"); // "private", "group", "supergroup", "channel"
            }
        } catch (Exception e) {
            log.warn("Could not extract chat type", e);
        }
        return "unknown";
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> extractLocation(Map<String, Object> message) {
        try {
            return (Map<String, Object>) message.get("location");
        } catch (Exception e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> extractReplyTo(Map<String, Object> message) {
        try {
            return (Map<String, Object>) message.get("reply_to_message");
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Обрабатывает сообщение с геолокацией
     */
    @Transactional
    private void handleLocationMessage(Map<String, Object> message, Map<String, Object> location, 
                                       Long userId, Long chatId) {
        try {
            Object latObj = location.get("latitude");
            Object lngObj = location.get("longitude");
            
            if (latObj == null || lngObj == null) {
                return;
            }
            
            Double lat = latObj instanceof Number ? ((Number) latObj).doubleValue() : null;
            Double lng = lngObj instanceof Number ? ((Number) lngObj).doubleValue() : null;
            
            if (lat == null || lng == null) {
                return;
            }
            
            // Определяем город по координатам
            Optional<com.willaaaaayy.tg_map_bot.model.City> city = cityService.getActiveCities().stream()
                    .filter(c -> cityService.isCoordinateInCity(lat, lng, c))
                    .findFirst();
            
            String label = "Геолокация";
            String text = (String) message.get("text");
            if (text != null && !text.trim().isEmpty()) {
                label = text.trim();
            }
            
            Marker marker = Marker.builder()
                    .label(label)
                    .lat(lat)
                    .lng(lng)
                    .status("unknown")
                    .reporterUserId(userId)
                    .telegramMessageId(extractMessageId(message))
                    .city(city.orElse(null))
                    .firstSeen(Instant.now())
                    .lastSeen(Instant.now())
                    .build();
            
            markerRepository.save(marker);
            log.info("Saved marker from location: {} ({}, {})", label, lat, lng);
            
            // Увеличиваем счетчик маркеров пользователя
            if (userId != null) {
                reputationService.incrementMarkersCount(userId);
            }
            
        } catch (Exception e) {
            log.error("Error handling location message", e);
        }
    }

    /**
     * Обучается на основе reply: связывает текст с геолокацией из исходного сообщения
     */
    @Transactional
    private void handleLearningFromReply(String text, Map<String, Object> location, 
                                         Long userId, Long chatId, Map<String, Object> message) {
        try {
            Object latObj = location.get("latitude");
            Object lngObj = location.get("longitude");
            
            if (latObj == null || lngObj == null) {
                return;
            }
            
            Double lat = latObj instanceof Number ? ((Number) latObj).doubleValue() : null;
            Double lng = lngObj instanceof Number ? ((Number) lngObj).doubleValue() : null;
            
            if (lat == null || lng == null) {
                return;
            }
            
            // Нормализуем текст (убираем лишние пробелы, приводим к нижнему регистру)
            String normalizedText = text.toLowerCase().trim()
                    .replaceAll("\\s+", " ")
                    .replaceAll("[^а-яёa-z0-9\\s]", "");
            
            // Определяем город
            Optional<com.willaaaaayy.tg_map_bot.model.City> city = cityService.getActiveCities().stream()
                    .filter(c -> cityService.isCoordinateInCity(lat, lng, c))
                    .findFirst();
            
            // Проверяем, есть ли уже такая запись
            Optional<com.willaaaaayy.tg_map_bot.model.LearnedLocation> existing = 
                    learnedLocationRepository.findByTextNormalized(normalizedText);
            
            if (existing.isPresent()) {
                // Увеличиваем счетчик использования и уверенность
                com.willaaaaayy.tg_map_bot.model.LearnedLocation learned = existing.get();
                learned.setUsageCount(learned.getUsageCount() + 1);
                learned.setLastUsed(Instant.now());
                // Увеличиваем уверенность (максимум 100)
                learned.setConfidence(Math.min(100, learned.getConfidence() + 5));
                learnedLocationRepository.save(learned);
                log.info("Updated learned location: '{}' -> ({}, {}) [confidence: {}]", 
                    text, lat, lng, learned.getConfidence());
            } else {
                // Создаем новую запись
                com.willaaaaayy.tg_map_bot.model.LearnedLocation learned = com.willaaaaayy.tg_map_bot.model.LearnedLocation.builder()
                        .text(text)
                        .textNormalized(normalizedText)
                        .lat(lat)
                        .lng(lng)
                        .city(city.orElse(null))
                        .confidence(50) // Начальная уверенность
                        .usageCount(1)
                        .firstLearned(Instant.now())
                        .lastUsed(Instant.now())
                        .build();
                
                learnedLocationRepository.save(learned);
                log.info("Learned new location: '{}' -> ({}, {})", text, lat, lng);
            }
            
            // Также создаем маркер
            Marker marker = Marker.builder()
                    .label(text)
                    .lat(lat)
                    .lng(lng)
                    .status(extractStatus(text.toLowerCase()))
                    .note(extractNote(text.toLowerCase()))
                    .reporterUserId(userId)
                    .telegramMessageId(extractMessageId(message))
                    .city(city.orElse(null))
                    .firstSeen(Instant.now())
                    .lastSeen(Instant.now())
                    .build();
            
            markerRepository.save(marker);
            log.info("Saved marker from learning: {}", marker);
            
            // Увеличиваем счетчик маркеров пользователя
            if (userId != null) {
                reputationService.incrementMarkersCount(userId);
            }
            
        } catch (Exception e) {
            log.error("Error learning from reply", e);
        }
    }

    /**
     * Проверяет, является ли сообщение "спасибо"
     */
    private boolean isThanksMessage(String text) {
        String lower = text.toLowerCase().trim();
        // Различные варианты "спасибо"
        return lower.matches(".*(спасибо|спс|благодарю|thanks|thank you|thx|ty).*") ||
               lower.equals("спс") || lower.equals("thx") || lower.equals("ty");
    }

    /**
     * Обрабатывает reply с "спасибо" - увеличивает репутацию автора исходного сообщения
     */
    @Transactional
    private void handleThanksReply(Long thankedUserId, Long thankingUserId, Long chatId, 
                                   Map<String, Object> repliedMessage) {
        try {
            // Увеличиваем репутацию
            reputationService.addThanks(thankedUserId, 5); // 5 очков за "спасибо"
            
            log.info("User {} thanked user {} (reputation increased)", thankingUserId, thankedUserId);
            
            // Опционально: отправляем подтверждение (можно отключить для групп)
            // telegramBotService.sendMessage(chatId, 
            //     "✅ Репутация пользователя увеличена!");
            
        } catch (Exception e) {
            log.error("Error handling thanks reply", e);
        }
    }

    /**
     * Обрабатывает команду /reputation
     */
    @Transactional(readOnly = true)
    private void handleReputationCommand(Long userId, Long chatId) {
        try {
            Optional<com.willaaaaayy.tg_map_bot.model.Reputation> reputation = 
                    reputationService.getReputation(userId);
            
            if (reputation.isPresent()) {
                com.willaaaaayy.tg_map_bot.model.Reputation rep = reputation.get();
                StringBuilder msg = new StringBuilder("⭐ Ваша репутация:\n\n");
                msg.append("🏆 Очки: ").append(rep.getScore()).append("\n");
                msg.append("🙏 Спасибо: ").append(rep.getThanksCount()).append("\n");
                msg.append("📍 Маркеров: ").append(rep.getMarkersCount()).append("\n");
                telegramBotService.sendMessage(chatId, msg.toString());
            } else {
                telegramBotService.sendMessage(chatId, 
                    "⭐ Ваша репутация: 0 очков\n\n" +
                    "Создавайте маркеры и получайте 'спасибо' от других пользователей!");
            }
        } catch (Exception e) {
            log.error("Error handling reputation command", e);
            telegramBotService.sendMessage(chatId, "❌ Ошибка при получении репутации");
        }
    }

    /**
     * Обрабатывает команду /top
     */
    @Transactional(readOnly = true)
    private void handleTopCommand(Long chatId) {
        try {
            List<com.willaaaaayy.tg_map_bot.model.Reputation> topUsers = 
                    reputationService.getTopUsers(10);
            
            if (topUsers.isEmpty()) {
                telegramBotService.sendMessage(chatId, 
                    "📊 Топ пользователей пока пуст.\n" +
                    "Создавайте маркеры и получайте 'спасибо'!");
                return;
            }
            
            StringBuilder msg = new StringBuilder("🏆 Топ пользователей:\n\n");
            for (int i = 0; i < Math.min(topUsers.size(), 10); i++) {
                com.willaaaaayy.tg_map_bot.model.Reputation rep = topUsers.get(i);
                String medal = i == 0 ? "🥇" : i == 1 ? "🥈" : i == 2 ? "🥉" : "  ";
                msg.append(String.format("%s %d. %d очков (%d маркеров, %d спасибо)\n",
                    medal, i + 1, rep.getScore(), rep.getMarkersCount(), rep.getThanksCount()));
            }
            
            telegramBotService.sendMessage(chatId, msg.toString());
        } catch (Exception e) {
            log.error("Error handling top command", e);
            telegramBotService.sendMessage(chatId, "❌ Ошибка при получении топа");
        }
    }

    /**
     * Получает URL карты из конфигурации
     */
    private String getMapUrl() {
        return mapUrl;
    }
}

