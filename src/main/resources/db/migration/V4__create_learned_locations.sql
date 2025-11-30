CREATE TABLE learned_locations (
    id BIGSERIAL PRIMARY KEY,
    text TEXT NOT NULL,
    text_normalized TEXT NOT NULL,
    lat DOUBLE PRECISION NOT NULL,
    lng DOUBLE PRECISION NOT NULL,
    city_id BIGINT REFERENCES cities(id),
    confidence INTEGER NOT NULL DEFAULT 50,
    usage_count INTEGER NOT NULL DEFAULT 1,
    first_learned TIMESTAMP WITH TIME ZONE NOT NULL,
    last_used TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_learned_text ON learned_locations(text_normalized);
CREATE INDEX idx_learned_city ON learned_locations(city_id);

