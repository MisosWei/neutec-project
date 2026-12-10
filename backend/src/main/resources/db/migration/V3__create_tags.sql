CREATE TABLE tags (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name             VARCHAR(50)  NOT NULL,
    create_user      BIGINT       NOT NULL,
    create_datetime  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    update_user      BIGINT       NOT NULL,
    update_datetime  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX uk_tags_name ON tags (lower(name));

CREATE TABLE article_tags (
    article_id  BIGINT NOT NULL REFERENCES articles (id) ON DELETE CASCADE,
    tag_id      BIGINT NOT NULL REFERENCES tags (id),
    PRIMARY KEY (article_id, tag_id)
);

CREATE INDEX idx_article_tags_tag_id ON article_tags (tag_id);
