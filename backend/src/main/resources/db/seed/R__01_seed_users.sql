-- 測試帳號：admin@example.com / admin、user@example.com / user（Email 已存在時略過）
INSERT INTO users (email, password_hash, display_name, create_user, update_user)
VALUES ('admin@example.com', '$2a$10$OzKRAo9mNtJcYhaXyH9M.uHFdg.VU6Ea4hoBs9RlJTJyPKUu2Ok9C', 'Admin', 0, 0),
       ('user@example.com', '$2a$10$UIPy0wMIDwpym25Tr.DAr.nPBn4G9h0.WD09MYpty.SmxiEgSxihe', 'User', 0, 0)
ON CONFLICT (lower(email)) WHERE is_deleted = false DO NOTHING;
