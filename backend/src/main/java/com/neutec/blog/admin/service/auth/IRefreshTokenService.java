package com.neutec.blog.admin.service.auth;

import com.neutec.blog.admin.dto.auth.RefreshTokenDto;
import com.neutec.blog.admin.exception.BusinessException;

public interface IRefreshTokenService {

    /**
     * 登入時簽發 Refresh Token，並刪除該使用者已過期的 Token。
     *
     * @param userId 使用者 ID
     * @return 新的 Refresh Token
     */
    RefreshTokenDto issue(long userId);

    /**
     * 換發 Refresh Token，有效期限與原本的相同；重複使用時同一次登入的 Token 全部失效。
     *
     * @param value 目前的 Refresh Token，可為空
     * @return 新的 Refresh Token
     * @throws BusinessException Token 不存在、已過期或重複使用
     */
    RefreshTokenDto rotate(String value);

    /**
     * 使同一次登入的 Refresh Token 全部失效；Token 不存在時不做任何事。
     *
     * @param value Refresh Token，可為空
     */
    void revoke(String value);
}
