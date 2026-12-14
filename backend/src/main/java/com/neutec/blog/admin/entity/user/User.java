package com.neutec.blog.admin.entity.user;

import com.neutec.blog.admin.entity.BaseEntity;
import com.neutec.blog.admin.enums.UserRole;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 使用者（軟刪除）。 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "users")
public class User extends BaseEntity {

    @Column(nullable = false)
    private String email;

    /** BCrypt 雜湊。 */
    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(name = "display_name", nullable = false, length = 50)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserRole role = UserRole.USER;

    @Column(name = "is_deleted", nullable = false)
    private boolean deleted;

    @Column(name = "delete_user")
    private Long deleteUser;

    @Column(name = "delete_datetime")
    private Instant deleteDatetime;
}
