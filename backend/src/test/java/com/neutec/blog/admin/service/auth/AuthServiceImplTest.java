package com.neutec.blog.admin.service.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.neutec.blog.admin.dto.auth.LoginRequestDto;
import com.neutec.blog.admin.dto.auth.LoginResponseDto;
import com.neutec.blog.admin.dto.auth.LoginUserDto;
import com.neutec.blog.admin.entity.user.User;
import com.neutec.blog.admin.enums.ErrorCode;
import com.neutec.blog.admin.exception.BusinessException;
import com.neutec.blog.admin.mapper.user.IUserMapper;
import com.neutec.blog.admin.repository.user.IUserRepository;
import com.neutec.blog.admin.security.JwtTokenService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    private static final String EMAIL = "user@example.com";

    @Mock
    private IUserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenService jwtTokenService;

    @Mock
    private IUserMapper userMapper;

    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        when(passwordEncoder.encode(anyString())).thenReturn("dummy-hash");
        authService = new AuthServiceImpl(userRepository, passwordEncoder, jwtTokenService, userMapper);
    }

    @Test
    void login_returnsTokenAndUser() {
        User user = user();
        LoginUserDto loginUser = new LoginUserDto(1L, EMAIL, "User");
        when(userRepository.findActiveByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret", "hash")).thenReturn(true);
        when(jwtTokenService.issue(any())).thenReturn("token");
        when(jwtTokenService.expiresInSeconds()).thenReturn(1800L);
        when(userMapper.toLoginUser(user)).thenReturn(loginUser);

        LoginResponseDto response = authService.login(new LoginRequestDto(EMAIL, "secret"));

        assertThat(response).isEqualTo(new LoginResponseDto("token", "Bearer", 1800, loginUser));
    }

    @Test
    void login_rejectsWrongPassword() {
        when(userRepository.findActiveByEmail(EMAIL)).thenReturn(Optional.of(user()));
        when(passwordEncoder.matches("wrong", "hash")).thenReturn(false);

        assertInvalidCredentials("wrong");
    }

    @Test
    void login_comparesDummyHash_andRejects_whenUserNotFound() {
        when(userRepository.findActiveByEmail(EMAIL)).thenReturn(Optional.empty());
        when(passwordEncoder.matches("secret", "dummy-hash")).thenReturn(true);

        assertInvalidCredentials("secret");
        verify(passwordEncoder).matches(eq("secret"), eq("dummy-hash"));
    }

    private void assertInvalidCredentials(String password) {
        assertThatThrownBy(() -> authService.login(new LoginRequestDto(EMAIL, password)))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.INVALID_CREDENTIALS));
        verify(jwtTokenService, never()).issue(any());
    }

    private static User user() {
        User user = new User();
        user.setEmail(EMAIL);
        user.setPasswordHash("hash");
        return user;
    }
}
