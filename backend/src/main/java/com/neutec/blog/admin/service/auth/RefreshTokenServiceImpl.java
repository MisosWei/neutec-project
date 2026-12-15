package com.neutec.blog.admin.service.auth;

import com.neutec.blog.admin.config.RefreshTokenProperties;
import com.neutec.blog.admin.dto.auth.RefreshTokenDto;
import com.neutec.blog.admin.entity.auth.RefreshToken;
import com.neutec.blog.admin.enums.ErrorCode;
import com.neutec.blog.admin.exception.BusinessException;
import com.neutec.blog.admin.repository.auth.IRefreshTokenRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class RefreshTokenServiceImpl implements IRefreshTokenService {

    private static final int TOKEN_BYTES = 32;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final IRefreshTokenRepository refreshTokenRepository;
    private final RefreshTokenProperties properties;

    /**
     * 刪除該使用者已過期的 Token 後，以新的登入識別碼簽發。
     *
     * @param userId 使用者 ID
     * @return 新的 Refresh Token
     */
    @Override
    @Transactional
    public RefreshTokenDto issue(long userId) {
        Instant now = Instant.now();
        refreshTokenRepository.deleteExpired(userId, now);
        return save(userId, UUID.randomUUID(), now.plus(properties.getExpiration()));
    }

    /**
     * 將目前的 Token 標記為已使用並簽發新的；超過寬限時間後重複使用時，刪除同一次登入的所有 Token。
     *
     * @param value 目前的 Refresh Token，可為空
     * @return 新的 Refresh Token
     * @throws BusinessException Token 不存在、已過期或重複使用
     */
    @Override
    @Transactional(noRollbackFor = BusinessException.class)
    public RefreshTokenDto rotate(String value) {
        RefreshToken token =
                findForUpdate(value)
                        .orElseThrow(() -> new BusinessException(ErrorCode.REFRESH_TOKEN_INVALID));
        Instant now = Instant.now();
        if (!now.isBefore(token.getExpireDatetime())) {
            throw new BusinessException(ErrorCode.REFRESH_TOKEN_INVALID);
        }
        if (token.getUseDatetime() == null) {
            token.setUseDatetime(now);
        } else if (now.isAfter(token.getUseDatetime().plus(properties.getReuseGrace()))) {
            log.warn(
                    "Refresh token reused: userId={} sessionId={}",
                    token.getUserId(),
                    token.getSessionId());
            refreshTokenRepository.deleteSession(token.getSessionId());
            throw new BusinessException(ErrorCode.REFRESH_TOKEN_INVALID);
        }
        return save(token.getUserId(), token.getSessionId(), token.getExpireDatetime());
    }

    /**
     * 刪除同一次登入的所有 Token。
     *
     * @param value Refresh Token，可為空
     */
    @Override
    @Transactional
    public void revoke(String value) {
        findForUpdate(value)
                .ifPresent(token -> refreshTokenRepository.deleteSession(token.getSessionId()));
    }

    /**
     * 鎖定同一次登入的所有 Token，並取得指定的 Token。
     *
     * @param value Token 原始值，可為空
     * @return 指定的 Token；不存在時為空
     */
    private Optional<RefreshToken> findForUpdate(String value) {
        if (value == null) {
            return Optional.empty();
        }
        String hash = hash(value);
        return refreshTokenRepository.findSessionForUpdate(hash).stream()
                .filter(token -> token.getTokenHash().equals(hash))
                .findFirst();
    }

    /**
     * 產生隨機的 Token，並保存其雜湊值。
     *
     * @param userId 使用者 ID
     * @param sessionId 登入識別碼
     * @param expireDatetime 有效期限
     * @return 包含原始值的 Refresh Token
     */
    private RefreshTokenDto save(long userId, UUID sessionId, Instant expireDatetime) {
        byte[] bytes = new byte[TOKEN_BYTES];
        RANDOM.nextBytes(bytes);
        String value = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        RefreshToken token = new RefreshToken();
        token.setUserId(userId);
        token.setSessionId(sessionId);
        token.setTokenHash(hash(value));
        token.setExpireDatetime(expireDatetime);
        refreshTokenRepository.save(token);
        return new RefreshTokenDto(userId, value, expireDatetime);
    }

    /**
     * 計算 SHA-256 雜湊。
     *
     * @param value Token 原始值
     * @return 十六進位的雜湊值
     */
    private static String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
