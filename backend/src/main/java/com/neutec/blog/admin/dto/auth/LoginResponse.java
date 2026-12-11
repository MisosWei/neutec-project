package com.neutec.blog.admin.dto.auth;

/**
 * 登入回應。
 *
 * @param accessToken JWT
 * @param tokenType 固定為 {@code Bearer}
 * @param expiresIn Token 有效秒數
 * @param user 登入的使用者
 */
public record LoginResponse(String accessToken, String tokenType, long expiresIn, LoginUser user) {

    /** 不輸出 Token。 */
    @Override
    public String toString() {
        return "LoginResponse[tokenType=" + tokenType + ", expiresIn=" + expiresIn + ", user=" + user + "]";
    }
}
