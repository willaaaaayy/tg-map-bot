package com.willaaaaayy.tg_map_bot.repository;

import com.willaaaaayy.tg_map_bot.model.LearnedLocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LearnedLocationRepository extends JpaRepository<LearnedLocation, Long> {
    
    // Поиск по нормализованному тексту
    @Query("SELECT l FROM LearnedLocation l WHERE l.textNormalized LIKE %:text% ORDER BY l.confidence DESC, l.usageCount DESC")
    List<LearnedLocation> findByTextContaining(@Param("text") String text);
    
    // Поиск точного совпадения
    Optional<LearnedLocation> findByTextNormalized(String textNormalized);
    
    // Поиск в городе
    @Query("SELECT l FROM LearnedLocation l WHERE l.city.id = :cityId AND l.textNormalized LIKE %:text% ORDER BY l.confidence DESC")
    List<LearnedLocation> findByCityAndText(@Param("cityId") Long cityId, @Param("text") String text);
}

