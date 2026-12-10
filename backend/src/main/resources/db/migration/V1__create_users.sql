CREATE TABLE users (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email            VARCHAR(255) NOT NULL,
    password_hash    VARCHAR(100) NOT NULL,          -- BCrypt 雜湊
    display_name     VARCHAR(50)  NOT NULL,          -- 文章列表顯示的作者名稱
    is_deleted       BOOLEAN      NOT NULL DEFAULT false,
    delete_user      BIGINT,
    delete_datetime  TIMESTAMPTZ,
    create_user      BIGINT       NOT NULL,
    create_datetime  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    update_user      BIGINT       NOT NULL,
    update_datetime  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_users_soft_delete CHECK (
        (is_deleted = false AND delete_user IS NULL     AND delete_datetime IS NULL) OR
        (is_deleted = true  AND delete_user IS NOT NULL AND delete_datetime IS NOT NULL)
    )
);

-- 只有「未刪除」的帳號之間 Email 不可重複，刪除後可重新使用
CREATE UNIQUE INDEX uk_users_email_active ON users (lower(email)) WHERE is_deleted = false;
