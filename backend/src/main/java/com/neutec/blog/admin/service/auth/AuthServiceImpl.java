package com.neutec.blog.admin.service.auth;

import com.neutec.blog.admin.dto.auth.LoginRequestDto;
import com.neutec.blog.admin.dto.auth.LoginResponseDto;
import com.neutec.blog.admin.entity.user.User;
import com.neutec.blog.admin.enums.ErrorCode;
import com.neutec.blog.admin.exception.BusinessException;
import com.neutec.blog.admin.mapper.user.IUserMapper;
import com.neutec.blog.admin.repository.user.IUserRepository;
import com.neutec.blog.admin.security.JwtTokenService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements IAuthService {

    private static final String TOKEN_TYPE = "Bearer";

    private final IUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final IUserMapper userMapper;

    /** 帳號不存在時用於比對的雜湊。 */
    private final String dummyHash;

    public AuthServiceImpl(
            IUserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService,
            IUserMapper userMapper) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.userMapper = userMapper;
        this.dummyHash = passwordEncoder.encode("dummy-password");
    }

    /**
     * 比對 BCrypt 密碼後簽發 Token；帳號不存在時仍執行一次比對。
     *
     * @param request 帳號與密碼
     * @return Token 與使用者資料
     * @throws BusinessException 帳號不存在、已刪除或密碼錯誤
     */
    @Override
    public LoginResponseDto login(LoginRequestDto request) {
        User user = userRepository.findActiveByEmail(request.getEmail()).orElse(null);
        String hash = user != null ? user.getPasswordHash() : dummyHash;
        boolean matches = passwordEncoder.matches(request.getPassword(), hash);
        if (user == null || !matches) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }
        return new LoginResponseDto(
                jwtTokenService.issue(user.getId()),
                TOKEN_TYPE,
                jwtTokenService.expiresInSeconds(),
                userMapper.toLoginUser(user));
    }
}
