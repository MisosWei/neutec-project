package com.neutec.blog.admin.service.auth;

import com.neutec.blog.admin.dto.auth.LoginRequest;
import com.neutec.blog.admin.dto.auth.LoginResponse;

public interface AuthService {

    /**
     * 驗證帳號密碼並簽發 Access Token。
     *
     * @throws com.neutec.blog.admin.exception.BusinessException 帳號不存在、已刪除或密碼錯誤
     */
    LoginResponse login(LoginRequest request);
}
