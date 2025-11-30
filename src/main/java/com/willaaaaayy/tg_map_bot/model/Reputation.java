package com.willaaaaayy.tg_map_bot.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "reputation", indexes = {
    @Index(name = "idx_reputation_user_id", columnList = "user_id"),
    @Index(name = "idx_reputation_score", columnList = "score")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Reputation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Long userId;

    @Column(nullable = false)
    private Integer score; // Общий счет репутации

    @Column(nullable = false)
    private Integer thanksCount; // Количество полученных "спасибо"

    @Column(nullable = false)
    private Integer markersCount; // Количество созданных маркеров

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;
}

