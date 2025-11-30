package com.willaaaaayy.tg_map_bot.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class YandexGeocoderService {
    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    @Value("${yandex.geocoder.api-key:}")
    private String apiKey;
    
    @Value("${yandex.geocoder.enabled:false}")
    private boolean enabled;
    
    private static final String YANDEX_GEOCODER_URL = "https://geocode-maps.yandex.ru/1.x/";
    
    /**
     * Геокодирует адрес через Yandex Geocoder API
     * @param address адрес для геокодирования
     * @param cityName название города (опционально, для улучшения точности)
     * @return результат геокодирования или пустое значение при ошибке
     */
    public Optional<GeocodeResult> geocode(String address, String cityName) {
        if (!enabled || apiKey == null || apiKey.isEmpty()) {
            log.debug("Yandex Geocoder disabled or API key not configured");
            return Optional.empty();
        }
        
        try {
            // Формируем полный адрес с городом
            String fullAddress = cityName != null && !cityName.isEmpty() 
                ? cityName + ", " + address 
                : address;
            
            String url = String.format("%s?apikey=%s&geocode=%s&format=json&results=1",
                YANDEX_GEOCODER_URL, apiKey, java.net.URLEncoder.encode(fullAddress, "UTF-8"));
            
            log.debug("Requesting Yandex Geocoder: {}", fullAddress);
            
            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            
            if (!response.getStatusCode().is2xxSuccessful()) {
                log.warn("Yandex Geocoder returned status: {}", response.getStatusCode());
                return Optional.empty();
            }
            
            JsonNode root = objectMapper.readTree(response.getBody());
            JsonNode responseNode = root.path("response");
            JsonNode geoObjectCollection = responseNode.path("GeoObjectCollection");
            JsonNode featureMember = geoObjectCollection.path("featureMember");
            
            if (!featureMember.isArray() || featureMember.size() == 0) {
                log.debug("No results from Yandex Geocoder for: {}", fullAddress);
                return Optional.empty();
            }
            
            JsonNode firstResult = featureMember.get(0).path("GeoObject");
            JsonNode point = firstResult.path("Point");
            String pos = point.path("pos").asText();
            
            if (pos == null || pos.isEmpty()) {
                log.warn("No coordinates in Yandex Geocoder response");
                return Optional.empty();
            }
            
            // Yandex возвращает координаты в формате "долгота широта"
            String[] coords = pos.split(" ");
            if (coords.length < 2) {
                log.warn("Invalid coordinates format from Yandex: {}", pos);
                return Optional.empty();
            }
            
            double lng = Double.parseDouble(coords[0]);
            double lat = Double.parseDouble(coords[1]);
            
            // Получаем полный адрес из ответа
            String formattedAddress = firstResult.path("metaDataProperty")
                .path("GeocoderMetaData")
                .path("text")
                .asText(address);
            
            log.info("Yandex Geocoder found: {} -> ({}, {})", formattedAddress, lat, lng);
            
            return Optional.of(GeocodeResult.builder()
                    .lat(lat)
                    .lng(lng)
                    .label(formattedAddress)
                    .source("yandex_geocoder")
                    .build());
                    
        } catch (Exception e) {
            log.error("Error calling Yandex Geocoder", e);
            return Optional.empty();
        }
    }
    
    /**
     * Обратное геокодирование: получение адреса по координатам
     */
    public Optional<String> reverseGeocode(double lat, double lng) {
        if (!enabled || apiKey == null || apiKey.isEmpty()) {
            return Optional.empty();
        }
        
        try {
            // Yandex использует формат "долгота,широта"
            String url = String.format("%s?apikey=%s&geocode=%s,%s&format=json&kind=house",
                YANDEX_GEOCODER_URL, apiKey, lng, lat);
            
            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            
            if (!response.getStatusCode().is2xxSuccessful()) {
                return Optional.empty();
            }
            
            JsonNode root = objectMapper.readTree(response.getBody());
            JsonNode responseNode = root.path("response");
            JsonNode geoObjectCollection = responseNode.path("GeoObjectCollection");
            JsonNode featureMember = geoObjectCollection.path("featureMember");
            
            if (!featureMember.isArray() || featureMember.size() == 0) {
                return Optional.empty();
            }
            
            JsonNode firstResult = featureMember.get(0).path("GeoObject");
            String address = firstResult.path("metaDataProperty")
                .path("GeocoderMetaData")
                .path("text")
                .asText();
            
            return Optional.of(address);
            
        } catch (Exception e) {
            log.error("Error calling Yandex reverse geocoder", e);
            return Optional.empty();
        }
    }
    
    @lombok.Builder
    @lombok.Data
    public static class GeocodeResult {
        private Double lat;
        private Double lng;
        private String label;
        private String source;
    }
}

