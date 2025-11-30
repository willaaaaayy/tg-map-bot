package com.willaaaaayy.tg_map_bot.repository;

import com.willaaaaayy.tg_map_bot.model.Reputation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReputationRepository extends JpaRepository<Reputation, Long> {
    Optional<Reputation> findByUserId(Long userId);
    
    // Топ пользователей по репутации
    @Query("SELECT r FROM Reputation r ORDER BY r.score DESC, r.thanksCount DESC LIMIT :limit")
    List<Reputation> findTopByScore(int limit);
    
    // Топ пользователей по количеству маркеров
    @Query("SELECT r FROM Reputation r ORDER BY r.markersCount DESC, r.score DESC LIMIT :limit")
    List<Reputation> findTopByMarkersCount(int limit);
}

