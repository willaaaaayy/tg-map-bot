CREATE TABLE markers (
    id BIGSERIAL PRIMARY KEY,
    lat DOUBLE PRECISION NOT NULL,
    lng DOUBLE PRECISION NOT NULL,
    label VARCHAR(255) NOT NULL,
    status VARCHAR(50) NOT NULL,
    note TEXT,
    reporter_user_id BIGINT,
    telegram_message_id BIGINT,
    first_seen TIMESTAMP WITH TIME ZONE NOT NULL,
    last_seen TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_markers_label ON markers(label);
CREATE INDEX idx_markers_status ON markers(status);
CREATE INDEX idx_markers_last_seen ON markers(last_seen DESC);

