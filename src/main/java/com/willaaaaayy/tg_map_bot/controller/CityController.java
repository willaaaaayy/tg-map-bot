package com.willaaaaayy.tg_map_bot.controller;

import com.willaaaaayy.tg_map_bot.model.City;
import com.willaaaaayy.tg_map_bot.repository.CityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CityController {
    private final CityRepository cityRepository;

    @GetMapping("/cities")
    public ResponseEntity<List<City>> getActiveCities() {
        List<City> cities = cityRepository.findByActiveTrue();
        return ResponseEntity.ok(cities);
    }

    @GetMapping("/cities/{id}")
    public ResponseEntity<City> getCity(@PathVariable Long id) {
        return cityRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}

