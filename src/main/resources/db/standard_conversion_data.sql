INSERT INTO conversion_units (code, name, category, aliases)
SELECT 'RUB', 'Российский рубль', 'CURRENCY', ARRAY['RUBLE', 'руб']
WHERE NOT EXISTS (SELECT 1 FROM conversion_units WHERE code = 'RUB');

INSERT INTO conversion_units (code, name, category, aliases)
SELECT 'EUR', 'Евро', 'CURRENCY', ARRAY['EURO', 'евро']
WHERE NOT EXISTS (SELECT 1 FROM conversion_units WHERE code = 'EUR');

INSERT INTO conversion_units (code, name, category, aliases)
SELECT 'USD', 'Доллар США', 'CURRENCY', ARRAY['DOLLAR', 'доллар']
WHERE NOT EXISTS (SELECT 1 FROM conversion_units WHERE code = 'USD');

INSERT INTO conversion_units (code, name, category, aliases)
SELECT 'CNY', 'Китайский юань', 'CURRENCY', ARRAY['YUAN', 'юань']
WHERE NOT EXISTS (SELECT 1 FROM conversion_units WHERE code = 'CNY');

INSERT INTO conversion_units (code, name, category, aliases)
SELECT 'KZT', 'Казахстанский тенге', 'CURRENCY', ARRAY['TENGE', 'тенге']
WHERE NOT EXISTS (SELECT 1 FROM conversion_units WHERE code = 'KZT');


INSERT INTO conversion_units (code, name, category, aliases)
SELECT 'm', 'Метр', 'LENGTH', ARRAY['METER', 'meter', 'м', 'метр']
WHERE NOT EXISTS (SELECT 1 FROM conversion_units WHERE code = 'm');

INSERT INTO conversion_units (code, name, category, aliases)
SELECT 'km', 'Километр', 'LENGTH', ARRAY['KILOMETER', 'километр', 'км']
WHERE NOT EXISTS (SELECT 1 FROM conversion_units WHERE code = 'km');

INSERT INTO conversion_units (code, name, category, aliases)
SELECT 'mi', 'Миля', 'LENGTH', ARRAY['MILE', 'MI', 'ми', 'миля']
WHERE NOT EXISTS (SELECT 1 FROM conversion_units WHERE code = 'mi');

INSERT INTO conversion_units (code, name, category, aliases)
SELECT 'cm', 'Сантиметр', 'LENGTH', ARRAY['CENTIMETER', 'CM', 'см', 'сантиметр']
WHERE NOT EXISTS (SELECT 1 FROM conversion_units WHERE code = 'cm');

INSERT INTO conversion_units (code, name, category, aliases)
SELECT 'in', 'Дюйм', 'LENGTH', ARRAY['INCH', 'IN', 'дюйм']
WHERE NOT EXISTS (SELECT 1 FROM conversion_units WHERE code = 'in');



INSERT INTO conversion_units (code, name, category, aliases)
SELECT 'kg', 'Килограмм', 'WEIGHT', ARRAY['KILOGRAM', 'KG', 'килограмм', 'кг']
WHERE NOT EXISTS (SELECT 1 FROM conversion_units WHERE code = 'kg');

INSERT INTO conversion_units (code, name, category, aliases)
SELECT 'g', 'Грамм', 'WEIGHT', ARRAY['GRAM', 'G', 'грамм', 'г']
WHERE NOT EXISTS (SELECT 1 FROM conversion_units WHERE code = 'g');

INSERT INTO conversion_units (code, name, category, aliases)
SELECT 't', 'Тонна', 'WEIGHT', ARRAY['TON', 'тонна', 'т']
WHERE NOT EXISTS (SELECT 1 FROM conversion_units WHERE code = 't');

INSERT INTO conversion_units (code, name, category, aliases)
SELECT 'lb', 'Фунт', 'WEIGHT', ARRAY['POUND', 'фунт']
WHERE NOT EXISTS (SELECT 1 FROM conversion_units WHERE code = 'lb');


INSERT INTO conversion_units (code, name, category, aliases)
SELECT '°C', 'Градус Цельсия', 'TEMPERATURE', ARRAY['C', 'c', 'CELSIUS', 'Цельсий']
WHERE NOT EXISTS (SELECT 1 FROM conversion_units WHERE code = '°C');

INSERT INTO conversion_units (code, name, category, aliases)
SELECT '°F', 'Градус Фаренгейта', 'TEMPERATURE', ARRAY['F', 'f', 'FAHRENHEIT', 'Фаренгейт']
WHERE NOT EXISTS (SELECT 1 FROM conversion_units WHERE code = '°F');

INSERT INTO conversion_units (code, name, category, aliases)
SELECT 'K', 'Кельвин', 'TEMPERATURE', ARRAY['k', 'KELVIN', 'Кельвин', 'К']
WHERE NOT EXISTS (SELECT 1 FROM conversion_units WHERE code = 'K');


INSERT INTO conversion_rates (
    from_unit_id, to_unit_id, multiplier, offset_value
)
SELECT
    f.id,
    t.id,
    CAST(
        CASE f.code
            WHEN 'm'  THEN 1
            WHEN 'km' THEN 1000
            WHEN 'mi' THEN 1609.344
            WHEN 'cm' THEN 0.01
            WHEN 'in' THEN 0.0254
        END
        /
        CASE t.code
            WHEN 'm'  THEN 1
            WHEN 'km' THEN 1000
            WHEN 'mi' THEN 1609.344
            WHEN 'cm' THEN 0.01
            WHEN 'in' THEN 0.0254
        END
        AS DECIMAL(20, 10)
    ),
    0
FROM conversion_units f
CROSS JOIN conversion_units t
WHERE f.category = 'LENGTH'
  AND t.category = 'LENGTH'
  AND NOT EXISTS (
      SELECT 1
      FROM conversion_rates r
      WHERE r.from_unit_id = f.id
        AND r.to_unit_id = t.id
  );

INSERT INTO conversion_rates (
    from_unit_id, to_unit_id, multiplier, offset_value
)
SELECT
    f.id,
    t.id,
    CAST(
        CASE f.code
            WHEN 'kg' THEN 1
            WHEN 'g'  THEN 0.001
            WHEN 't'  THEN 1000
            WHEN 'lb' THEN 0.45359237
        END
        /
        CASE t.code
            WHEN 'kg' THEN 1
            WHEN 'g'  THEN 0.001
            WHEN 't'  THEN 1000
            WHEN 'lb' THEN 0.45359237
        END
        AS DECIMAL(20, 10)
    ),
    0
FROM conversion_units f
CROSS JOIN conversion_units t
WHERE f.category = 'WEIGHT'
  AND t.category = 'WEIGHT'
  AND NOT EXISTS (
      SELECT 1
      FROM conversion_rates r
      WHERE r.from_unit_id = f.id
        AND r.to_unit_id = t.id
  );

INSERT INTO conversion_rates (
    from_unit_id, to_unit_id, multiplier, offset_value
)
SELECT
    f.id,
    t.id,
    CAST(
        CASE f.code || '>' || t.code
            WHEN '°C>°C' THEN 1
            WHEN '°C>°F' THEN 1.8
            WHEN '°C>K'  THEN 1

            WHEN '°F>°C' THEN 0.5555555556
            WHEN '°F>°F' THEN 1
            WHEN '°F>K'  THEN 0.5555555556

            WHEN 'K>°C'  THEN 1
            WHEN 'K>°F'  THEN 1.8
            WHEN 'K>K'   THEN 1
        END
        AS DECIMAL(20, 10)
    ),
    CAST(
        CASE f.code || '>' || t.code
            WHEN '°C>°C' THEN 0
            WHEN '°C>°F' THEN 32
            WHEN '°C>K'  THEN 273.15

            WHEN '°F>°C' THEN -17.7777777778
            WHEN '°F>°F' THEN 0
            WHEN '°F>K'  THEN 255.3722222222

            WHEN 'K>°C'  THEN -273.15
            WHEN 'K>°F'  THEN -459.67
            WHEN 'K>K'   THEN 0
        END
        AS DECIMAL(20, 10)
    )
FROM conversion_units f
CROSS JOIN conversion_units t
WHERE f.category = 'TEMPERATURE'
  AND t.category = 'TEMPERATURE'
  AND NOT EXISTS (
      SELECT 1
      FROM conversion_rates r
      WHERE r.from_unit_id = f.id
        AND r.to_unit_id = t.id
  );

INSERT INTO conversion_rates (
    from_unit_id, to_unit_id, multiplier, offset_value
)
SELECT
    f.id,
    t.id,
    CAST(
        CASE f.code
            WHEN 'RUB' THEN 1
            WHEN 'USD' THEN 84.3414
            WHEN 'EUR' THEN 95.8709
            WHEN 'CNY' THEN 12.5355
            WHEN 'KZT' THEN 1.91
        END
        /
        CASE t.code
            WHEN 'RUB' THEN 1
            WHEN 'USD' THEN 84.3414
            WHEN 'EUR' THEN 95.8709
            WHEN 'CNY' THEN 12.5355
            WHEN 'KZT' THEN 1.91
        END
        AS DECIMAL(20, 10)
    ),
    0
FROM conversion_units f
CROSS JOIN conversion_units t
WHERE f.category = 'CURRENCY'
  AND t.category = 'CURRENCY'
  AND NOT EXISTS (
      SELECT 1
      FROM conversion_rates r
      WHERE r.from_unit_id = f.id
        AND r.to_unit_id = t.id
  );