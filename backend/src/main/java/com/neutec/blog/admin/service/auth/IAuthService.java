package com.neutec.blog.admin.service.auth;

import com.neutec.blog.admin.dto.auth.AuthResultDto;
import com.neutec.blog.admin.dto.auth.LoginRequestDto;
import com.neutec.blog.admin.exception.BusinessException;

public interface IAuthService {

    /**
     * 驗證帳號密碼並簽發 Access Token 與 Refresh Token；成功時使瀏覽器原本的登入失效。
     *
     * @param request 帳號與密碼
     * @param previousRefreshToken 瀏覽器原本的 Refresh Token，可為空
     * @return Token 與使用者資料
     * @throws BusinessException 帳號不存在、已刪除或密碼錯誤
     */
    AuthResultDto login(LoginRequestDto request, String previousRefreshToken);

    /**
     * 以 Refresh Token 換發新的 Access Token 與 Refresh Token。
     *
     * @param refreshToken 目前的 Refresh Token，可為空
     * @return Token 與使用者資料
     * @throws BusinessException Refresh Token 無效，或使用者已刪除
     */
    AuthResultDto refresh(String refreshToken);

    /**
     * 登出，使該次登入的 Refresh Token 全部失效。
     *
     * @param refreshToken 目前的 Refresh Token，可為空
     */
    void logout(String refreshToken);
}
