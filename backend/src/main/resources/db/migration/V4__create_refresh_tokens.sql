CREATE TABLE refresh_tokens (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id          BIGINT       NOT NULL REFERENCES users (id),
    session_id       UUID         NOT NULL,          -- 同一次登入換發的 Token 相同
    token_hash       VARCHAR(64)  NOT NULL,          -- SHA-256 雜湊（十六進位）
    expire_datetime  TIMESTAMPTZ  NOT NULL,
    use_datetime     TIMESTAMPTZ,                    -- 換發時間，未使用為 NULL
    create_user      BIGINT       NOT NULL,
    create_datetime  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    update_user      BIGINT       NOT NULL,
    update_datetime  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_refresh_tokens_token_hash UNIQUE (token_hash)
);

CREATE INDEX idx_refresh_tokens_user_id    ON refresh_tokens (user_id);
CREATE INDEX idx_refresh_tokens_session_id ON refresh_tokens (session_id);
