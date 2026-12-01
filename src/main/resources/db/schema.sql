DROP TABLE IF EXISTS custom_conversions;
DROP TABLE IF EXISTS conversion_rates;
DROP TABLE IF EXISTS conversion_history;
DROP TABLE IF EXISTS conversion_units;

CREATE TABLE conversion_units (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(32) NOT NULL,
    name VARCHAR(100) NOT NULL,
    category VARCHAR(20) NOT NULL,
    aliases VARCHAR(100) ARRAY,
    chat_id BIGINT,
    CONSTRAINT uk_conversion_units_chat_code
        UNIQUE (chat_id, code)
);

CREATE TABLE conversion_rates (
    from_unit_id BIGINT NOT NULL,
    to_unit_id BIGINT NOT NULL,
    multiplier DECIMAL(20, 10) NOT NULL,
    offset_value DECIMAL(20, 10) NOT NULL DEFAULT 0,

    PRIMARY KEY (from_unit_id, to_unit_id),

    CONSTRAINT fk_conversion_rates_from
        FOREIGN KEY (from_unit_id) REFERENCES conversion_units(id),

    CONSTRAINT fk_conversion_rates_to
        FOREIGN KEY (to_unit_id) REFERENCES conversion_units(id),

    CONSTRAINT chk_conversion_rates_multiplier
        CHECK (multiplier <> 0)
);

CREATE TABLE custom_conversions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    chat_id BIGINT NOT NULL,
    from_unit_id BIGINT NOT NULL,
    to_unit_id BIGINT NOT NULL,
    rate DECIMAL(20, 10) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_custom_from
        FOREIGN KEY (from_unit_id) REFERENCES conversion_units(id),

    CONSTRAINT fk_custom_to
        FOREIGN KEY (to_unit_id) REFERENCES conversion_units(id),

    CONSTRAINT uk_custom_conv
        UNIQUE (chat_id, from_unit_id, to_unit_id)
);

CREATE TABLE conversion_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    chat_id BIGINT NOT NULL,
    input VARCHAR(255) NOT NULL,
    result VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
