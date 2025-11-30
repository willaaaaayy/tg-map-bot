package com.willaaaaayy.tg_map_bot.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "learned_locations", indexes = {
    @Index(name = "idx_learned_text", columnList = "text_normalized"),
    @Index(name = "idx_learned_city", columnList = "city_id")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LearnedLocation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String text; // Оригинальный текст сообщения

    @Column(nullable = false, columnDefinition = "TEXT")
    private String textNormalized; // Нормализованный текст для поиска

    @Column(nullable = false)
    private Double lat;

    @Column(nullable = false)
    private Double lng;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "city_id")
    private City city;

    @Column(nullable = false)
    private Integer confidence; // Уровень уверенности (1-100)

    @Column(nullable = false)
    private Integer usageCount; // Сколько раз использовалось

    @Column(nullable = false)
    private Instant firstLearned;

    @Column(nullable = false)
    private Instant lastUsed;
}

