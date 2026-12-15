package com.neutec.blog.admin.controller.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.neutec.blog.admin.app.BlogAdminApplication;
import com.neutec.blog.admin.config.JwtProperties;
import com.neutec.blog.admin.config.RefreshTokenProperties;
import com.neutec.blog.admin.dto.auth.AuthResultDto;
import com.neutec.blog.admin.dto.auth.LoginResponseDto;
import com.neutec.blog.admin.dto.auth.LoginUserDto;
import com.neutec.blog.admin.dto.auth.RefreshTokenDto;
import com.neutec.blog.admin.enums.ErrorCode;
import com.neutec.blog.admin.enums.UserRole;
import com.neutec.blog.admin.exception.BusinessException;
import com.neutec.blog.admin.security.RefreshTokenCookie;
import com.neutec.blog.admin.security.SecurityConfig;
import com.neutec.blog.admin.security.SecurityErrorHandler;
import com.neutec.blog.admin.service.auth.IAuthService;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(AuthController.class)
@ContextConfiguration(classes = BlogAdminApplication.class)
@Import({SecurityConfig.class, SecurityErrorHandler.class, RefreshTokenCookie.class})
@EnableConfigurationProperties({JwtProperties.class, RefreshTokenProperties.class})
@ActiveProfiles("test")
@ExtendWith(OutputCaptureExtension.class)
class AuthControllerTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private IAuthService authService;

    @Test
    void login_returnsToken_andLogsUserIdAndIp(CapturedOutput output) throws Exception {
        when(authService.login(any(), any()))
                .thenReturn(
                        new AuthResultDto(
                                new LoginResponseDto(
                                        "token",
                                        "Bearer",
                                        1800,
                                        new LoginUserDto(
                                                1L, "user@example.com", "User", UserRole.USER)),
                                new RefreshTokenDto(1, "refresh", Instant.now().plusSeconds(60))));

        login("{\"email\":\"user@example.com\",\"password\":\"secret\"}")
                .andExpect(status().isOk())
                .andExpect(cookie().value("refresh_token", "refresh"))
                .andExpect(jsonPath("$.refreshToken").doesNotExist())
                .andExpect(jsonPath("$.accessToken").value("token"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(1800))
                .andExpect(jsonPath("$.user.id").value(1))
                .andExpect(jsonPath("$.user.email").value("user@example.com"))
                .andExpect(jsonPath("$.user.displayName").value("User"))
                .andExpect(jsonPath("$.user.role").value("USER"));

        assertThat(output).contains("Login succeeded: userId=1 ip=127.0.0.1");
    }

    @Test
    void login_returnsInvalidCredentials() throws Exception {
        when(authService.login(any(), any()))
                .thenThrow(new BusinessException(ErrorCode.INVALID_CREDENTIALS));

        login("{\"email\":\"user@example.com\",\"password\":\"wrong\"}")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.detail").value("帳號或密碼錯誤"));
    }

    @Test
    void login_validatesFields() throws Exception {
        login("{\"email\":\"not-an-email\",\"password\":\"\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(
                        jsonPath("$.errors[?(@.field == 'email')].message", hasItem("Email 格式不正確")))
                .andExpect(
                        jsonPath("$.errors[?(@.field == 'password')].message", hasItem("請輸入密碼")));
        verifyNoInteractions(authService);
    }

    private ResultActions login(String body) throws Exception {
        return mockMvc.perform(
                post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
