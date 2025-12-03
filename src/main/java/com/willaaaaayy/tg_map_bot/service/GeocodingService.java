package com.willaaaaayy.tg_map_bot.service;

import com.willaaaaayy.tg_map_bot.model.City;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.text.similarity.LevenshteinDistance;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Slf4j
public class GeocodingService {
    private final RulesService rulesService;
    private final CityService cityService;
    private final com.willaaaaayy.tg_map_bot.repository.LearnedLocationRepository learnedLocationRepository;
    private final YandexGeocoderService yandexGeocoderService;
    private final LevenshteinDistance levenshteinDistance = new LevenshteinDistance();

    /**
     * Пытается найти координаты по тексту сообщения
     * Сначала проверяет алиасы из rules.json, затем пытается найти адрес в городе
     */
    @org.springframework.transaction.annotation.Transactional
    public Optional<GeocodeResult> geocode(String text, Long userId) {
        String lowerText = text.toLowerCase();

        // 1. Проверяем алиасы из rules.json (сначала точное совпадение, потом fuzzy)
        Map<String, Object> aliases = rulesService.getAliases();
        String bestMatch = null;
        Double bestScore = null;
        Map<String, Object> bestConfig = null;
        
        for (Map.Entry<String, Object> entry : aliases.entrySet()) {
            String alias = entry.getKey();
            String lowerAlias = alias.toLowerCase();
            
            // Точное совпадение
            if (lowerText.contains(lowerAlias)) {
                bestMatch = alias;
                @SuppressWarnings("unchecked")
                Map<String, Object> config = (Map<String, Object>) entry.getValue();
                bestConfig = config;
                bestScore = 1.0; // Точное совпадение
                break;
            }
            
            // Fuzzy matching
            @SuppressWarnings("unchecked")
            Map<String, Object> aliasConfig = (Map<String, Object>) entry.getValue();
            Object fuzzyObj = aliasConfig.get("fuzzy");
            if (fuzzyObj != null) {
                double fuzzyThreshold = ((Number) fuzzyObj).doubleValue();
                
                // Ищем алиас в тексте с учетом опечаток
                String[] words = lowerText.split("\\s+");
                for (String word : words) {
                    if (word.length() >= 3) { // Минимум 3 символа для fuzzy
                        int distance = levenshteinDistance.apply(lowerAlias, word);
                        int maxLen = Math.max(lowerAlias.length(), word.length());
                        double similarity = 1.0 - ((double) distance / maxLen);
                        
                        if (similarity >= fuzzyThreshold && (bestScore == null || similarity > bestScore)) {
                            bestMatch = alias;
                            bestConfig = aliasConfig;
                            bestScore = similarity;
                            log.debug("Fuzzy match: '{}' ~ '{}' (similarity: {})", alias, word, similarity);
                        }
                    }
                }
            }
        }
        
        // Если нашли совпадение (точное или fuzzy)
        if (bestMatch != null && bestConfig != null) {
            @SuppressWarnings("unchecked")
            java.util.List<Number> coords = (java.util.List<Number>) bestConfig.get("coords");
            
            if (coords != null && coords.size() >= 2) {
                log.info("Found alias '{}' with coords (match type: {})", bestMatch, 
                    bestScore == 1.0 ? "exact" : "fuzzy");
                return Optional.of(GeocodeResult.builder()
                        .lat(coords.get(0).doubleValue())
                        .lng(coords.get(1).doubleValue())
                        .label(bestMatch)
                        .source(bestScore == 1.0 ? "alias" : "alias_fuzzy")
                        .build());
            }
        }

        // 2. Проверяем обученные локации (learned locations)
        String normalizedText = text.toLowerCase().trim()
                .replaceAll("\\s+", " ")
                .replaceAll("[^а-яёa-z0-9\\s]", "");
        
        // Сначала ищем точное совпадение
        Optional<com.willaaaaayy.tg_map_bot.model.LearnedLocation> exactMatch = 
                learnedLocationRepository.findByTextNormalized(normalizedText);
        
        if (exactMatch.isPresent()) {
            com.willaaaaayy.tg_map_bot.model.LearnedLocation learned = exactMatch.get();
            log.info("Found learned location: '{}' -> ({}, {}) [confidence: {}]", 
                text, learned.getLat(), learned.getLng(), learned.getConfidence());
            
            // Увеличиваем счетчик использования
            learned.setUsageCount(learned.getUsageCount() + 1);
            learned.setLastUsed(java.time.Instant.now());
            learnedLocationRepository.save(learned);
            
            return Optional.of(GeocodeResult.builder()
                    .lat(learned.getLat())
                    .lng(learned.getLng())
                    .label(learned.getText())
                    .city(learned.getCity())
                    .source("learned")
                    .build());
        }
        
        // Ищем частичное совпадение в обученных локациях
        java.util.List<com.willaaaaayy.tg_map_bot.model.LearnedLocation> partialMatches = 
                learnedLocationRepository.findByTextContaining(normalizedText);
        
        if (!partialMatches.isEmpty()) {
            // Берем наиболее уверенную и часто используемую
            com.willaaaaayy.tg_map_bot.model.LearnedLocation best = partialMatches.get(0);
            log.info("Found partial learned location: '{}' -> ({}, {}) [confidence: {}]", 
                text, best.getLat(), best.getLng(), best.getConfidence());
            
            best.setUsageCount(best.getUsageCount() + 1);
            best.setLastUsed(java.time.Instant.now());
            learnedLocationRepository.save(best);
            
            return Optional.of(GeocodeResult.builder()
                    .lat(best.getLat())
                    .lng(best.getLng())
                    .label(best.getText())
                    .city(best.getCity())
                    .source("learned_partial")
                    .build());
        }

        // 3. Пытаемся найти город и адрес в тексте
        Optional<City> userCity = cityService.getUserCity(userId);
        if (userCity.isEmpty()) {
            // Пытаемся найти город в тексте
            for (City city : cityService.getActiveCities()) {
                // Загружаем имя города в рамках транзакции
                String cityName = city.getName();
                if (lowerText.contains(cityName.toLowerCase())) {
                    userCity = Optional.of(city);
                    break;
                }
            }
        }

        if (userCity.isPresent()) {
            City city = userCity.get();
            // Загружаем имя города в рамках транзакции, чтобы избежать LazyInitializationException
            String cityName = city.getName();
            // Пытаемся извлечь адрес (улица, дом и т.д.)
            String address = extractAddress(text, cityName);
            if (address != null && !address.isEmpty()) {
                // Проверяем, есть ли обученная локация для этого адреса в городе
                java.util.List<com.willaaaaayy.tg_map_bot.model.LearnedLocation> cityMatches = 
                        learnedLocationRepository.findByCityAndText(city.getId(), normalizedText);
                
                if (!cityMatches.isEmpty()) {
                    com.willaaaaayy.tg_map_bot.model.LearnedLocation learned = cityMatches.get(0);
                    log.info("Found learned location in city: '{}' -> ({}, {})", 
                        address, learned.getLat(), learned.getLng());
                    
                    learned.setUsageCount(learned.getUsageCount() + 1);
                    learned.setLastUsed(java.time.Instant.now());
                    learnedLocationRepository.save(learned);
                    
                    return Optional.of(GeocodeResult.builder()
                            .lat(learned.getLat())
                            .lng(learned.getLng())
                            .label(learned.getText())
                            .city(city)
                            .source("learned_city")
                            .build());
                }
                
                // Пытаемся использовать Yandex Geocoder
                Optional<YandexGeocoderService.GeocodeResult> yandexResult = 
                        yandexGeocoderService.geocode(address, cityName);
                
                if (yandexResult.isPresent()) {
                    YandexGeocoderService.GeocodeResult yandex = yandexResult.get();
                    log.info("Yandex Geocoder found: '{}' -> ({}, {})", address, yandex.getLat(), yandex.getLng());
                    
                    // Сохраняем результат в обученные локации для кеширования
                    saveToLearnedLocations(address, normalizedText, yandex.getLat(), yandex.getLng(), city);
                    
                    return Optional.of(GeocodeResult.builder()
                            .lat(yandex.getLat())
                            .lng(yandex.getLng())
                            .label(yandex.getLabel())
                            .city(city)
                            .source("yandex_geocoder")
                            .build());
                }
                
                // Fallback: возвращаем центр города, если Yandex не сработал
                log.info("Found address '{}' in city '{}', using city center (Yandex Geocoder unavailable)", 
                    address, cityName);
                return Optional.of(GeocodeResult.builder()
                        .lat(city.getCenterLat())
                        .lng(city.getCenterLng())
                        .label(address)
                        .city(city)
                        .source("city_center")
                        .build());
            }
        }

        return Optional.empty();
    }

    /**
     * Извлекает адрес из текста (улица, дом, пересечение и т.д.)
     */
    private String extractAddress(String text, String cityName) {
        // Убираем название города из текста
        String withoutCity = text.replaceAll("(?i)" + Pattern.quote(cityName), "").trim();
        
        // Паттерны для различных форматов адресов
        // 1. Пересечение улиц: "улица1 и улица2", "ул. X и ул. Y"
        Pattern intersectionPattern = Pattern.compile(
            "(?:ул\\.?|улица)?\\s*([А-ЯЁ][А-Яа-яё\\s\\-]+?)\\s+(?:и|&|пересечение|пересек|пересекается)\\s+(?:ул\\.?|улица)?\\s*([А-ЯЁ][А-Яа-яё\\s\\-]+)",
            Pattern.CASE_INSENSITIVE
        );
        java.util.regex.Matcher intersectionMatcher = intersectionPattern.matcher(withoutCity);
        if (intersectionMatcher.find()) {
            String street1 = intersectionMatcher.group(1).trim();
            String street2 = intersectionMatcher.group(2).trim();
            String intersection = street1 + " и " + street2;
            
            // Пытаемся найти координаты пересечения через Yandex Geocoder (если доступен)
            try {
                Optional<YandexGeocoderService.GeocodeResult> intersectionResult = 
                        yandexGeocoderService.geocode(intersection, cityName);
                if (intersectionResult.isPresent()) {
                    log.debug("Found intersection via Yandex: {} -> ({}, {})", 
                        intersection, intersectionResult.get().getLat(), intersectionResult.get().getLng());
                }
            } catch (Exception e) {
                log.debug("Yandex Geocoder not available for intersection lookup", e);
            }
            
            return intersection;
        }
        
        // 2. Улица с домом: "улица X дом Y", "ул. X, д. Y"
        Pattern streetHousePattern = Pattern.compile(
            "(?:ул\\.?|улица)\\s+([А-ЯЁ][А-Яа-яё\\s]+?)(?:\\s*[,\\s]+(?:дом|д\\.?|строение|стр\\.?)\\s*(\\d+[А-Яа-я]?))?",
            Pattern.CASE_INSENSITIVE
        );
        java.util.regex.Matcher streetHouseMatcher = streetHousePattern.matcher(withoutCity);
        if (streetHouseMatcher.find()) {
            String street = streetHouseMatcher.group(1).trim();
            String house = streetHouseMatcher.group(2);
            if (house != null) {
                return street + ", д. " + house;
            }
            return street;
        }
        
        // 3. Просто название улицы (слова с заглавной буквы)
        String[] words = withoutCity.split("\\s+");
        StringBuilder address = new StringBuilder();
        boolean foundStreet = false;
        
        for (String word : words) {
            // Пропускаем служебные слова
            if (word.matches("(?i)(город|улица|ул\\.?|дом|д\\.?|строение|стр\\.?|чисто|грязно|грязь|и|&)")) {
                continue;
            }
            
            // Если слово начинается с заглавной буквы или содержит цифры - вероятно часть адреса
            if (!word.isEmpty() && (Character.isUpperCase(word.charAt(0)) || word.matches(".*\\d+.*"))) {
                if (address.length() > 0) {
                    address.append(" ");
                }
                address.append(word);
                foundStreet = true;
            } else if (foundStreet && word.matches("\\d+[А-Яа-я]?")) {
                // Номер дома после улицы
                address.append(", д. ").append(word);
            }
        }
        
        return address.length() > 0 ? address.toString() : null;
    }

    /**
     * Сохраняет результат геокодирования в обученные локации для кеширования
     */
    @org.springframework.transaction.annotation.Transactional
    private void saveToLearnedLocations(String text, String normalizedText, 
                                       Double lat, Double lng, City city) {
        try {
            // Проверяем, есть ли уже такая запись
            Optional<com.willaaaaayy.tg_map_bot.model.LearnedLocation> existing = 
                    learnedLocationRepository.findByTextNormalized(normalizedText);
            
            if (existing.isEmpty()) {
                // Создаем новую запись с высокой уверенностью (т.к. от Yandex)
                com.willaaaaayy.tg_map_bot.model.LearnedLocation learned = 
                        com.willaaaaayy.tg_map_bot.model.LearnedLocation.builder()
                        .text(text)
                        .textNormalized(normalizedText)
                        .lat(lat)
                        .lng(lng)
                        .city(city)
                        .confidence(90) // Высокая уверенность для результатов от Yandex
                        .usageCount(1)
                        .firstLearned(java.time.Instant.now())
                        .lastUsed(java.time.Instant.now())
                        .build();
                
                learnedLocationRepository.save(learned);
                log.debug("Saved Yandex geocoding result to learned locations: {}", text);
            }
        } catch (Exception e) {
            log.warn("Error saving to learned locations", e);
        }
    }

    @lombok.Builder
    @lombok.Data
    public static class GeocodeResult {
        private Double lat;
        private Double lng;
        private String label;
        private City city;
        private String source; // "alias", "city_center", "geocoder", "yandex_geocoder", "learned"
    }
}

