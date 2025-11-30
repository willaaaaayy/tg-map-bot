package com.willaaaaayy.tg_map_bot.repository;

import com.willaaaaayy.tg_map_bot.model.UserCity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserCityRepository extends JpaRepository<UserCity, Long> {
    Optional<UserCity> findByUserIdAndIsDefaultTrue(Long userId);
    List<UserCity> findByUserId(Long userId);
    Optional<UserCity> findByUserIdAndCityId(Long userId, Long cityId);
}

