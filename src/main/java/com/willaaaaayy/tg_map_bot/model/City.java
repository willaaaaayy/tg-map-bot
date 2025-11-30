package com.willaaaaayy.tg_map_bot.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "cities")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class City {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name; // "Саратов", "Москва" и т.д.

    @Column(nullable = false)
    private Double centerLat; // Центр города

    @Column(nullable = false)
    private Double centerLng;

    // Область видимости (bounding box)
    @Column(nullable = false)
    private Double minLat; // Минимальная широта

    @Column(nullable = false)
    private Double maxLat; // Максимальная широта

    @Column(nullable = false)
    private Double minLng; // Минимальная долгота

    @Column(nullable = false)
    private Double maxLng; // Максимальная долгота

    @Column(nullable = false)
    private Integer defaultZoom; // Уровень зума по умолчанию (например, 13)

    @Column(nullable = false)
    private Boolean active; // Активен ли город
}

