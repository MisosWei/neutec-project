CREATE TABLE articles (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title            VARCHAR(100) NOT NULL CHECK (btrim(title) <> ''),
    content          TEXT         NOT NULL CHECK (btrim(content) <> ''),
    status           VARCHAR(20)  NOT NULL DEFAULT 'DRAFT'
                     CHECK (status IN ('DRAFT', 'PUBLISHED')),
    author_id        BIGINT       NOT NULL REFERENCES users (id),
    version          BIGINT       NOT NULL DEFAULT 0,   -- 樂觀鎖
    create_user      BIGINT       NOT NULL,
    create_datetime  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    update_user      BIGINT       NOT NULL,
    update_datetime  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_articles_author_id       ON articles (author_id);
CREATE INDEX idx_articles_create_datetime ON articles (create_datetime DESC);
