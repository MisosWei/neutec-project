-- 測試帳號：admin@example.com / admin、user1@example.com / user1、user2@example.com / user2（Email 已存在時只更新角色）
INSERT INTO users (email, password_hash, display_name, role, create_user, update_user)
VALUES ('admin@example.com', '$2a$10$OzKRAo9mNtJcYhaXyH9M.uHFdg.VU6Ea4hoBs9RlJTJyPKUu2Ok9C', 'Admin', 'ADMIN', 0, 0),
       ('user1@example.com', '$2a$10$ameE6rQvyi72AZZuoPhRMeKxL36/fWWdb0Llrfaa95niArP/qs7qa', '小明', 'USER', 0, 0),
       ('user2@example.com', '$2a$10$Tv3LgYNJhQVmj/bCanbMRu0xMjkciHS9J9n8Wd6kaNLSoiUZ9CLqi', '小華', 'USER', 0, 0)
ON CONFLICT (lower(email)) WHERE is_deleted = false DO UPDATE SET role = EXCLUDED.role;
