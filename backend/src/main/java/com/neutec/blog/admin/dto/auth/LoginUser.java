package com.neutec.blog.admin.dto.auth;

/** 登入回應中的使用者資料。 */
public record LoginUser(Long id, String email, String displayName) {}
