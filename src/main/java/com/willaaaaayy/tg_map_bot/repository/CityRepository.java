package com.willaaaaayy.tg_map_bot.repository;

import com.willaaaaayy.tg_map_bot.model.City;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CityRepository extends JpaRepository<City, Long> {
    List<City> findByActiveTrue();
    Optional<City> findByNameIgnoreCase(String name);
}

