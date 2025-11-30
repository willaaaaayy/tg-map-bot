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
    public ResponseEntity<List<Marker>> getAllMarkers(
            @RequestParam(required = false) Long cityId,
            @RequestParam(required = false) String status) {
        List<Marker> markers;
        if (cityId != null) {
            markers = markerRepository.findByCityId(cityId);
        } else {
            markers = markerRepository.findAllByOrderByLastSeenDesc();
        }
        
        // Фильтрация по статусу
        if (status != null && !status.isEmpty()) {
            markers = markers.stream()
                    .filter(m -> status.equalsIgnoreCase(m.getStatus()))
                    .toList();
        }
        
        return ResponseEntity.ok(markers);
    }

    @GetMapping("/markers/{id}")
    public ResponseEntity<Marker> getMarker(@PathVariable Long id) {
        return markerRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/markers/statistics")
    public ResponseEntity<MarkerStatistics> getStatistics(
            @RequestParam(required = false) Long cityId) {
        List<Marker> markers;
        if (cityId != null) {
            markers = markerRepository.findByCityId(cityId);
        } else {
            markers = markerRepository.findAllByOrderByLastSeenDesc();
        }
        
        long total = markers.size();
        long clean = markers.stream().filter(m -> "clean".equals(m.getStatus())).count();
        long dirty = markers.stream().filter(m -> "dirty".equals(m.getStatus())).count();
        long unknown = markers.stream().filter(m -> "unknown".equals(m.getStatus())).count();
        
        MarkerStatistics stats = new MarkerStatistics(total, clean, dirty, unknown);
        return ResponseEntity.ok(stats);
    }

    public record MarkerStatistics(
            long total,
            long clean,
            long dirty,
            long unknown
    ) {}
}

