package com.neutec.blog.admin.service.auth;

import com.neutec.blog.admin.dto.auth.LoginRequest;
import com.neutec.blog.admin.dto.auth.LoginResponse;
import com.neutec.blog.admin.entity.user.User;
import com.neutec.blog.admin.exception.BusinessException;
import com.neutec.blog.admin.exception.ErrorCode;
import com.neutec.blog.admin.mapper.user.UserMapper;
import com.neutec.blog.admin.repository.user.UserRepository;
import com.neutec.blog.admin.security.JwtTokenService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements AuthService {

    private static final String TOKEN_TYPE = "Bearer";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final UserMapper userMapper;

    /** 帳號不存在時用於比對的雜湊。 */
    private final String dummyHash;

    public AuthServiceImpl(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService,
            UserMapper userMapper) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.userMapper = userMapper;
        this.dummyHash = passwordEncoder.encode("dummy-password");
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findActiveByEmail(request.email()).orElse(null);
        String hash = user != null ? user.getPasswordHash() : dummyHash;
        boolean matches = passwordEncoder.matches(request.password(), hash);
        if (user == null || !matches) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }
        return new LoginResponse(
                jwtTokenService.issue(user.getId()),
                TOKEN_TYPE,
                jwtTokenService.expiresInSeconds(),
                userMapper.toLoginUser(user));
    }
}
