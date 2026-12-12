package com.neutec.blog.admin.service.auth;

import com.neutec.blog.admin.dto.auth.LoginRequestDto;
import com.neutec.blog.admin.dto.auth.LoginResponseDto;
import com.neutec.blog.admin.exception.BusinessException;

public interface IAuthService {

    /**
     * 驗證帳號密碼並簽發 Access Token。
     *
     * @param request 帳號與密碼
     * @return Token 與使用者資料
     * @throws BusinessException 帳號不存在、已刪除或密碼錯誤
     */
    LoginResponseDto login(LoginRequestDto request);
}
