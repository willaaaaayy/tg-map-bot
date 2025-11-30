package com.willaaaaayy.tg_map_bot.repository;

import com.willaaaaayy.tg_map_bot.model.Marker;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MarkerRepository extends JpaRepository<Marker, Long> {
    List<Marker> findAllByOrderByLastSeenDesc();
    
    // Поиск по городу через связь
    @org.springframework.data.jpa.repository.Query("SELECT m FROM Marker m WHERE m.city.id = :cityId ORDER BY m.lastSeen DESC")
    List<Marker> findByCityId(@org.springframework.data.repository.query.Param("cityId") Long cityId);
}

