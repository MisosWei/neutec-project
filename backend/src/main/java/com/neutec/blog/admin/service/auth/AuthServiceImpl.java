package com.neutec.blog.admin.service.auth;

import com.neutec.blog.admin.dto.auth.AuthResultDto;
import com.neutec.blog.admin.dto.auth.LoginRequestDto;
import com.neutec.blog.admin.dto.auth.LoginResponseDto;
import com.neutec.blog.admin.dto.auth.RefreshTokenDto;
import com.neutec.blog.admin.entity.user.User;
import com.neutec.blog.admin.enums.ErrorCode;
import com.neutec.blog.admin.exception.BusinessException;
import com.neutec.blog.admin.mapper.user.IUserMapper;
import com.neutec.blog.admin.repository.user.IUserRepository;
import com.neutec.blog.admin.security.JwtTokenService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements IAuthService {

    private static final String TOKEN_TYPE = "Bearer";

    private final IUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final IRefreshTokenService refreshTokenService;
    private final IUserMapper userMapper;

    /** 帳號不存在時用於比對的雜湊。 */
    private final String dummyHash;

    public AuthServiceImpl(
            IUserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService,
            IRefreshTokenService refreshTokenService,
            IUserMapper userMapper) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.refreshTokenService = refreshTokenService;
        this.userMapper = userMapper;
        this.dummyHash = passwordEncoder.encode("dummy-password");
    }

    /**
     * 比對 BCrypt 密碼後簽發 Token，並使瀏覽器原本的登入失效；帳號不存在時仍執行一次比對。
     *
     * @param request 帳號與密碼
     * @param previousRefreshToken 瀏覽器原本的 Refresh Token，可為空
     * @return Token 與使用者資料
     * @throws BusinessException 帳號不存在、已刪除或密碼錯誤
     */
    @Override
    public AuthResultDto login(LoginRequestDto request, String previousRefreshToken) {
        User user = userRepository.findActiveByEmail(request.getEmail()).orElse(null);
        String hash = user != null ? user.getPasswordHash() : dummyHash;
        boolean matches = passwordEncoder.matches(request.getPassword(), hash);
        if (user == null || !matches) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }
        refreshTokenService.revoke(previousRefreshToken);
        return toResult(user, refreshTokenService.issue(user.getId()));
    }

    /**
     * 換發 Refresh Token 後簽發 Access Token；使用者已刪除時一併使 Refresh Token 失效。
     *
     * <p>發生未預期的錯誤時還原換發，原本的 Refresh Token 仍可使用。
     *
     * @param refreshToken 目前的 Refresh Token，可為空
     * @return Token 與使用者資料
     * @throws BusinessException Refresh Token 無效，或使用者已刪除
     */
    @Override
    @Transactional(noRollbackFor = BusinessException.class)
    public AuthResultDto refresh(String refreshToken) {
        RefreshTokenDto rotated = refreshTokenService.rotate(refreshToken);
        User user = userRepository.findByIdAndDeletedFalse(rotated.getUserId()).orElse(null);
        if (user == null) {
            refreshTokenService.revoke(rotated.getValue());
            throw new BusinessException(ErrorCode.REFRESH_TOKEN_INVALID);
        }
        return toResult(user, rotated);
    }

    /**
     * 使該次登入的 Refresh Token 全部失效。
     *
     * @param refreshToken 目前的 Refresh Token，可為空
     */
    @Override
    public void logout(String refreshToken) {
        refreshTokenService.revoke(refreshToken);
    }

    /**
     * 簽發 Access Token 並組成登入結果。
     *
     * @param user 使用者
     * @param refreshToken Refresh Token
     * @return Token 與使用者資料
     */
    private AuthResultDto toResult(User user, RefreshTokenDto refreshToken) {
        LoginResponseDto response =
                new LoginResponseDto(
                        jwtTokenService.issue(user.getId()),
                        TOKEN_TYPE,
                        jwtTokenService.expiresInSeconds(),
                        userMapper.toLoginUser(user));
        return new AuthResultDto(response, refreshToken);
    }
}
