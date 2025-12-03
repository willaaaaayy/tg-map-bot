package com.willaaaaayy.tg_map_bot.service;

import com.willaaaaayy.tg_map_bot.model.City;
import com.willaaaaayy.tg_map_bot.model.UserCity;
import com.willaaaaayy.tg_map_bot.repository.CityRepository;
import com.willaaaaayy.tg_map_bot.repository.UserCityRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
@org.springframework.transaction.annotation.Transactional(readOnly = true)
public class CityService {
    private final CityRepository cityRepository;
    private final UserCityRepository userCityRepository;

    public List<City> getActiveCities() {
        return cityRepository.findByActiveTrue();
    }

    public Optional<City> getCityByName(String name) {
        return cityRepository.findByNameIgnoreCase(name);
    }

    public Optional<City> getUserCity(Long userId) {
        return userCityRepository.findByUserIdAndIsDefaultTrue(userId)
                .map(UserCity::getCity);
    }

    @org.springframework.transaction.annotation.Transactional
    public void setUserCity(Long userId, Long cityId) {
        // Снимаем флаг default со всех городов пользователя
        List<UserCity> userCities = userCityRepository.findByUserId(userId);
        for (UserCity uc : userCities) {
            uc.setIsDefault(false);
        }
        userCityRepository.saveAll(userCities);

        // Устанавливаем новый город по умолчанию
        Optional<UserCity> existing = userCityRepository.findByUserIdAndCityId(userId, cityId);
        if (existing.isPresent()) {
            UserCity uc = existing.get();
            uc.setIsDefault(true);
            userCityRepository.save(uc);
        } else {
            City city = cityRepository.findById(cityId)
                    .orElseThrow(() -> new IllegalArgumentException("City not found: " + cityId));
            UserCity userCity = UserCity.builder()
                    .userId(userId)
                    .city(city)
                    .isDefault(true)
                    .build();
            userCityRepository.save(userCity);
        }
        log.info("Set default city {} for user {}", cityId, userId);
    }

    public boolean isCoordinateInCity(Double lat, Double lng, City city) {
        return lat >= city.getMinLat() && lat <= city.getMaxLat() &&
               lng >= city.getMinLng() && lng <= city.getMaxLng();
    }
}

