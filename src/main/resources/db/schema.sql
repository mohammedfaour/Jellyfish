CREATE TABLE IF NOT EXISTS questions (
    id       INTEGER PRIMARY KEY AUTOINCREMENT,
    text     TEXT    NOT NULL UNIQUE COLLATE NOCASE
                     CHECK (length(trim(text)) > 0),
    answer1  TEXT    NOT NULL CHECK (length(trim(answer1)) > 0),
    answer2  TEXT    NOT NULL CHECK (length(trim(answer2)) > 0),
    answer3  TEXT    NOT NULL CHECK (length(trim(answer3)) > 0),
    answer4  TEXT    NOT NULL CHECK (length(trim(answer4)) > 0),
    correct  INTEGER NOT NULL CHECK (correct BETWEEN 1 AND 4),
    level    TEXT    NOT NULL CHECK (level IN ('EASY', 'MEDIUM', 'HARD')),
    topic    TEXT,
    source   TEXT,
    explanation TEXT
);

CREATE INDEX IF NOT EXISTS idx_questions_level ON questions(level);