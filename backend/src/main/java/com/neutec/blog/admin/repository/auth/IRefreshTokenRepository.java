package com.neutec.blog.admin.repository.auth;

import com.neutec.blog.admin.entity.auth.RefreshToken;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IRefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    /**
     * 以其中一個 Token 的雜湊值，查詢同一次登入的所有 Token，並鎖定至交易結束。
     *
     * @param tokenHash 其中一個 Token 的雜湊值
     * @return 同一次登入的所有 Token，包含傳入的 Token；不存在時為空清單
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(
            """
            select t from RefreshToken t
            where t.sessionId = (select s.sessionId from RefreshToken s where s.tokenHash = :tokenHash)
            order by t.id
            """)
    List<RefreshToken> findSessionForUpdate(@Param("tokenHash") String tokenHash);

    /**
     * 刪除同一次登入的所有 Token。
     *
     * @param sessionId 登入識別碼
     */
    @Modifying
    @Query("delete from RefreshToken t where t.sessionId = :sessionId")
    void deleteSession(@Param("sessionId") UUID sessionId);

    /**
     * 刪除使用者已過期的 Token。
     *
     * @param userId 使用者 ID
     * @param now 目前時間
     */
    @Modifying
    @Query("delete from RefreshToken t where t.userId = :userId and t.expireDatetime <= :now")
    void deleteExpired(@Param("userId") long userId, @Param("now") Instant now);
}
