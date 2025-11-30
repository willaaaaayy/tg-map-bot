CREATE TABLE cities (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE,
    center_lat DOUBLE PRECISION NOT NULL,
    center_lng DOUBLE PRECISION NOT NULL,
    min_lat DOUBLE PRECISION NOT NULL,
    max_lat DOUBLE PRECISION NOT NULL,
    min_lng DOUBLE PRECISION NOT NULL,
    max_lng DOUBLE PRECISION NOT NULL,
    default_zoom INTEGER NOT NULL DEFAULT 13,
    active BOOLEAN NOT NULL DEFAULT true
);

CREATE TABLE user_cities (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    city_id BIGINT NOT NULL REFERENCES cities(id) ON DELETE CASCADE,
    is_default BOOLEAN NOT NULL DEFAULT false,
    UNIQUE(user_id, city_id)
);

CREATE INDEX idx_user_cities_user_id ON user_cities(user_id);
CREATE INDEX idx_user_cities_city_id ON user_cities(city_id);
CREATE INDEX idx_cities_active ON cities(active);

-- Добавляем поле city_id в markers для связи с городом
ALTER TABLE markers ADD COLUMN city_id BIGINT REFERENCES cities(id);

CREATE INDEX idx_markers_city_id ON markers(city_id);

-- Вставляем Саратов как пример
INSERT INTO cities (name, center_lat, center_lng, min_lat, max_lat, min_lng, max_lng, default_zoom, active)
VALUES (
    'Саратов',
    51.533, 46.034,  -- Центр
    51.40, 51.66,    -- Широта (min, max)
    45.80, 46.30,    -- Долгота (min, max)
    13,
    true
);

