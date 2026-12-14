package com.neutec.blog.admin.entity.auth;

import com.neutec.blog.admin.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Refresh Token，只保存雜湊值。 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "refresh_tokens")
public class RefreshToken extends BaseEntity {

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    /** 登入識別碼，同一次登入換發的 Token 相同。 */
    @Column(name = "session_id", nullable = false, updatable = false)
    private UUID sessionId;

    /** SHA-256 雜湊（十六進位）。 */
    @Column(name = "token_hash", nullable = false, updatable = false, length = 64)
    private String tokenHash;

    @Column(name = "expire_datetime", nullable = false, updatable = false)
    private Instant expireDatetime;

    /** 第一次用於換發的時間，未使用時為空。 */
    @Column(name = "use_datetime")
    private Instant useDatetime;
}
