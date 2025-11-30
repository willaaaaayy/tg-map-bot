package com.willaaaaayy.tg_map_bot.controller;

import com.willaaaaayy.tg_map_bot.model.Marker;
import com.willaaaaayy.tg_map_bot.repository.MarkerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class MarkerController {
    private final MarkerRepository markerRepository;

    @GetMapping("/markers")
    public ResponseEntity<List<Marker>> getAllMarkers() {
        List<Marker> markers = markerRepository.findAllByOrderByLastSeenDesc();
        return ResponseEntity.ok(markers);
    }

    @GetMapping("/markers/{id}")
    public ResponseEntity<Marker> getMarker(@PathVariable Long id) {
        return markerRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}

