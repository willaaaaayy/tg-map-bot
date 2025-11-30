package com.willaaaaayy.tg_map_bot.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "user_cities", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"user_id", "city_id"})
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserCity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId; // Telegram user ID

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "city_id", nullable = false)
    private City city;

    @Column(nullable = false)
    private Boolean isDefault; // Город по умолчанию для пользователя
}

