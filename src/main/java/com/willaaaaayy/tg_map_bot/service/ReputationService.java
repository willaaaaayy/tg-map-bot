package com.willaaaaayy.tg_map_bot.service;

import com.willaaaaayy.tg_map_bot.model.Reputation;
import com.willaaaaayy.tg_map_bot.repository.ReputationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReputationService {
    private final ReputationRepository reputationRepository;

    /**
     * Получить или создать репутацию для пользователя
     */
    @Transactional
    public Reputation getOrCreateReputation(Long userId) {
        return reputationRepository.findByUserId(userId)
                .orElseGet(() -> {
                    Reputation reputation = Reputation.builder()
                            .userId(userId)
                            .score(0)
                            .thanksCount(0)
                            .markersCount(0)
                            .createdAt(Instant.now())
                            .updatedAt(Instant.now())
                            .build();
                    return reputationRepository.save(reputation);
                });
    }

    /**
     * Увеличить репутацию за "спасибо"
     */
    @Transactional
    public void addThanks(Long userId, int points) {
        Reputation reputation = getOrCreateReputation(userId);
        reputation.setThanksCount(reputation.getThanksCount() + 1);
        reputation.setScore(reputation.getScore() + points);
        reputation.setUpdatedAt(Instant.now());
        reputationRepository.save(reputation);
        log.info("Added {} points to user {} reputation (total: {})", points, userId, reputation.getScore());
    }

    /**
     * Увеличить счетчик маркеров
     */
    @Transactional
    public void incrementMarkersCount(Long userId) {
        Reputation reputation = getOrCreateReputation(userId);
        reputation.setMarkersCount(reputation.getMarkersCount() + 1);
        reputation.setUpdatedAt(Instant.now());
        reputationRepository.save(reputation);
    }

    /**
     * Получить репутацию пользователя
     */
    public Optional<Reputation> getReputation(Long userId) {
        return reputationRepository.findByUserId(userId);
    }

    /**
     * Получить топ пользователей по репутации
     */
    public List<Reputation> getTopUsers(int limit) {
        return reputationRepository.findTopByScore(limit);
    }

    /**
     * Получить топ пользователей по количеству маркеров
     */
    public List<Reputation> getTopByMarkers(int limit) {
        return reputationRepository.findTopByMarkersCount(limit);
    }
}

