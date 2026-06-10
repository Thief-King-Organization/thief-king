-- Skull King / Thief King - Card Type Seed Data (72 cards)
-- Only inserts if the table is empty (idempotent)

INSERT INTO card_types (id, category, suit, number, description)
SELECT * FROM (VALUES
  -- Green suit - 14 cards
  ('VERDE_1',  'NUMERO', 'VERDE', 1,  'Verde 1'),
  ('VERDE_2',  'NUMERO', 'VERDE', 2,  'Verde 2'),
  ('VERDE_3',  'NUMERO', 'VERDE', 3,  'Verde 3'),
  ('VERDE_4',  'NUMERO', 'VERDE', 4,  'Verde 4'),
  ('VERDE_5',  'NUMERO', 'VERDE', 5,  'Verde 5'),
  ('VERDE_6',  'NUMERO', 'VERDE', 6,  'Verde 6'),
  ('VERDE_7',  'NUMERO', 'VERDE', 7,  'Verde 7'),
  ('VERDE_8',  'NUMERO', 'VERDE', 8,  'Verde 8'),
  ('VERDE_9',  'NUMERO', 'VERDE', 9,  'Verde 9'),
  ('VERDE_10', 'NUMERO', 'VERDE', 10, 'Verde 10'),
  ('VERDE_11', 'NUMERO', 'VERDE', 11, 'Verde 11'),
  ('VERDE_12', 'NUMERO', 'VERDE', 12, 'Verde 12'),
  ('VERDE_13', 'NUMERO', 'VERDE', 13, 'Verde 13'),
  ('VERDE_14', 'NUMERO', 'VERDE', 14, 'Verde 14'),

  -- Purple suit - 14 cards
  ('MORADO_1',  'NUMERO', 'MORADO', 1,  'Morado 1'),
  ('MORADO_2',  'NUMERO', 'MORADO', 2,  'Morado 2'),
  ('MORADO_3',  'NUMERO', 'MORADO', 3,  'Morado 3'),
  ('MORADO_4',  'NUMERO', 'MORADO', 4,  'Morado 4'),
  ('MORADO_5',  'NUMERO', 'MORADO', 5,  'Morado 5'),
  ('MORADO_6',  'NUMERO', 'MORADO', 6,  'Morado 6'),
  ('MORADO_7',  'NUMERO', 'MORADO', 7,  'Morado 7'),
  ('MORADO_8',  'NUMERO', 'MORADO', 8,  'Morado 8'),
  ('MORADO_9',  'NUMERO', 'MORADO', 9,  'Morado 9'),
  ('MORADO_10', 'NUMERO', 'MORADO', 10, 'Morado 10'),
  ('MORADO_11', 'NUMERO', 'MORADO', 11, 'Morado 11'),
  ('MORADO_12', 'NUMERO', 'MORADO', 12, 'Morado 12'),
  ('MORADO_13', 'NUMERO', 'MORADO', 13, 'Morado 13'),
  ('MORADO_14', 'NUMERO', 'MORADO', 14, 'Morado 14'),

  -- Yellow suit - 14 cards
  ('AMARILLO_1',  'NUMERO', 'AMARILLO', 1,  'Amarillo 1'),
  ('AMARILLO_2',  'NUMERO', 'AMARILLO', 2,  'Amarillo 2'),
  ('AMARILLO_3',  'NUMERO', 'AMARILLO', 3,  'Amarillo 3'),
  ('AMARILLO_4',  'NUMERO', 'AMARILLO', 4,  'Amarillo 4'),
  ('AMARILLO_5',  'NUMERO', 'AMARILLO', 5,  'Amarillo 5'),
  ('AMARILLO_6',  'NUMERO', 'AMARILLO', 6,  'Amarillo 6'),
  ('AMARILLO_7',  'NUMERO', 'AMARILLO', 7,  'Amarillo 7'),
  ('AMARILLO_8',  'NUMERO', 'AMARILLO', 8,  'Amarillo 8'),
  ('AMARILLO_9',  'NUMERO', 'AMARILLO', 9,  'Amarillo 9'),
  ('AMARILLO_10', 'NUMERO', 'AMARILLO', 10, 'Amarillo 10'),
  ('AMARILLO_11', 'NUMERO', 'AMARILLO', 11, 'Amarillo 11'),
  ('AMARILLO_12', 'NUMERO', 'AMARILLO', 12, 'Amarillo 12'),
  ('AMARILLO_13', 'NUMERO', 'AMARILLO', 13, 'Amarillo 13'),
  ('AMARILLO_14', 'NUMERO', 'AMARILLO', 14, 'Amarillo 14'),

  -- Black suit (Trump) - 14 cards
  ('NEGRO_1',  'NUMERO', 'NEGRO', 1,  'Triunfo — El palo negro es triunfo. Gana a cualquier otro palo.'),
  ('NEGRO_2',  'NUMERO', 'NEGRO', 2,  'Triunfo — El palo negro es triunfo. Gana a cualquier otro palo.'),
  ('NEGRO_3',  'NUMERO', 'NEGRO', 3,  'Triunfo — El palo negro es triunfo. Gana a cualquier otro palo.'),
  ('NEGRO_4',  'NUMERO', 'NEGRO', 4,  'Triunfo — El palo negro es triunfo. Gana a cualquier otro palo.'),
  ('NEGRO_5',  'NUMERO', 'NEGRO', 5,  'Triunfo — El palo negro es triunfo. Gana a cualquier otro palo.'),
  ('NEGRO_6',  'NUMERO', 'NEGRO', 6,  'Triunfo — El palo negro es triunfo. Gana a cualquier otro palo.'),
  ('NEGRO_7',  'NUMERO', 'NEGRO', 7,  'Triunfo — El palo negro es triunfo. Gana a cualquier otro palo.'),
  ('NEGRO_8',  'NUMERO', 'NEGRO', 8,  'Triunfo — El palo negro es triunfo. Gana a cualquier otro palo.'),
  ('NEGRO_9',  'NUMERO', 'NEGRO', 9,  'Triunfo — El palo negro es triunfo. Gana a cualquier otro palo.'),
  ('NEGRO_10', 'NUMERO', 'NEGRO', 10, 'Triunfo — El palo negro es triunfo. Gana a cualquier otro palo.'),
  ('NEGRO_11', 'NUMERO', 'NEGRO', 11, 'Triunfo — El palo negro es triunfo. Gana a cualquier otro palo.'),
  ('NEGRO_12', 'NUMERO', 'NEGRO', 12, 'Triunfo — El palo negro es triunfo. Gana a cualquier otro palo.'),
  ('NEGRO_13', 'NUMERO', 'NEGRO', 13, 'Triunfo — El palo negro es triunfo. Gana a cualquier otro palo.'),
  ('NEGRO_14', 'NUMERO', 'NEGRO', 14, 'Triunfo — El palo negro es triunfo. Gana a cualquier otro palo.'),

  -- Escape cards (Huida) - 5 cards
  ('HUIDA_1', 'HUIDA', NULL, NULL, 'Huida — No gana ninguna baza. Siempre pierde, solo sirve para descartar.'),
  ('HUIDA_2', 'HUIDA', NULL, NULL, 'Huida — No gana ninguna baza. Siempre pierde, solo sirve para descartar.'),
  ('HUIDA_3', 'HUIDA', NULL, NULL, 'Huida — No gana ninguna baza. Siempre pierde, solo sirve para descartar.'),
  ('HUIDA_4', 'HUIDA', NULL, NULL, 'Huida — No gana ninguna baza. Siempre pierde, solo sirve para descartar.'),
  ('HUIDA_5', 'HUIDA', NULL, NULL, 'Huida — No gana ninguna baza. Siempre pierde, solo sirve para descartar.'),

  -- Pirate cards (Ladrón) - 5 cards
  ('AMANTE_BANDIDO', 'LADRON', NULL, NULL, 'Ladrón — Roba la baza. Gana a cartas numéricas y a Viuda Negra. Pierde contra Rey Ladrón.'),
  ('BARON_ROSSO', 'LADRON', NULL, NULL, 'Ladrón — Roba la baza. Gana a cartas numéricas y a Viuda Negra. Pierde contra Rey Ladrón.'),
  ('JULIA_JADE', 'LADRON', NULL, NULL, 'Ladrón — Roba la baza. Gana a cartas numéricas y a Viuda Negra. Pierde contra Rey Ladrón.'),
  ('KIKO_KIKEZ', 'LADRON', NULL, NULL, 'Ladrón — Roba la baza. Gana a cartas numéricas y a Viuda Negra. Pierde contra Rey Ladrón.'),
  ('ROSA_DEL_ANIO', 'LADRON', NULL, NULL, 'Ladrón — Roba la baza. Gana a cartas numéricas y a Viuda Negra. Pierde contra Rey Ladrón.'),

  -- Mermaid cards (Viuda Negra) - 2 cards
  ('VIUDA_NEGRA_1', 'VIUDA_NEGRA', NULL, NULL, 'Viuda Negra — Gana a Rey Ladrón y a cartas numéricas. Pierde contra Ladrones. Si Rey Ladrón está en la misma baza, gana a todo.'),
  ('VIUDA_NEGRA_2', 'VIUDA_NEGRA', NULL, NULL, 'Viuda Negra — Gana a Rey Ladrón y a cartas numéricas. Pierde contra Ladrones. Si Rey Ladrón está en la misma baza, gana a todo.'),

  -- Tigress (Gata Ladrona) - 1 card
  ('GATA_LADRONA', 'GATA_LADRONA', NULL, NULL, 'Gata Ladrona — Puede jugarse como Huida (no gana la baza) o como Ladrón (roba la baza). Eliges al jugarla.'),

  -- Skull King (Rey Ladrón) - 1 card
  ('REY_LADRON', 'REY_LADRON', NULL, NULL, 'Rey Ladrón — Gana a Ladrones y a cartas numéricas. Pierde siempre contra Viuda Negra.'),

  -- Policia (Policia) - 1 card
  ('POLICIA', 'POLICIA', NULL, NULL, 'Policía — Anula la baza. Todos juegan su carta, pero nadie gana la baza.'),

  -- Guante Blanco (Guante Blanco) - 1 card
  ('GUANTE_BLANCO', 'GUANTE_BLANCO', NULL, NULL, 'Guante Blanco — Anula el valor de las cartas especiales y los palos, gana la carta alta.')
) AS v(id, category, suit, number, description)
WHERE NOT EXISTS (SELECT 1 FROM card_types);
