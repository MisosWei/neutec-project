package com.neutec.blog.admin.security;

import com.neutec.blog.admin.config.JwtProperties;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import jakarta.servlet.DispatcherType;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

/**
 * 安全設定：無狀態的 JWT 驗證。
 *
 * <p>不需登入的路徑：登入、換發與登出 API、健康檢查、Swagger（僅在啟用時）；其他路徑皆需登入。
 */
@Configuration(proxyBeanMethods = false)
@EnableWebSecurity
public class SecurityConfig {

    private static final String[] PUBLIC_AUTH_PATHS = {
        "/api/v1/auth/login", "/api/v1/auth/refresh", "/api/v1/auth/logout"
    };
    private static final String HEALTH_PATH = "/actuator/health";
    private static final String[] SWAGGER_PATHS = {
        "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**"
    };

    /**
     * 設定各路徑的存取規則、JWT 驗證與錯誤處理。
     *
     * @param http Spring Security 的設定物件
     * @param errorHandler 401 / 403 的處理
     * @param apiDocsEnabled 是否啟用 Swagger
     * @return 安全過濾鏈
     */
    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityErrorHandler errorHandler,
            @Value("${springdoc.api-docs.enabled:false}") boolean apiDocsEnabled) {
        return http.csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(
                        session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> {
                    requests.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll();
                    requests.requestMatchers(HttpMethod.POST, PUBLIC_AUTH_PATHS).permitAll();
                    requests.requestMatchers(HttpMethod.GET, HEALTH_PATH).permitAll();
                    if (apiDocsEnabled) {
                        requests.requestMatchers(HttpMethod.GET, SWAGGER_PATHS).permitAll();
                    }
                    requests.anyRequest().authenticated();
                })
                .oauth2ResourceServer(oauth2 ->
                        oauth2.jwt(Customizer.withDefaults())
                                .bearerTokenResolver(bearerTokenResolver())
                                .authenticationEntryPoint(errorHandler)
                                .accessDeniedHandler(errorHandler))
                .exceptionHandling(handling ->
                        handling.authenticationEntryPoint(errorHandler)
                                .accessDeniedHandler(errorHandler))
                .build();
    }

    /**
     * 使用 BCrypt 處理密碼。
     *
     * @return 密碼編碼器
     */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * 以設定的金鑰簽發 JWT。
     *
     * @param properties JWT 設定
     * @return JWT 編碼器
     */
    @Bean
    JwtEncoder jwtEncoder(JwtProperties properties) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(secretKey(properties)));
    }

    /**
     * 以設定的金鑰驗證 JWT 的簽章與有效時間。
     *
     * @param properties JWT 設定
     * @return JWT 解碼器
     */
    @Bean
    JwtDecoder jwtDecoder(JwtProperties properties) {
        NimbusJwtDecoder decoder =
                NimbusJwtDecoder.withSecretKey(secretKey(properties))
                        .macAlgorithm(MacAlgorithm.HS256)
                        .build();
        decoder.setJwtValidator(new JwtExpiryValidator());
        return decoder;
    }

    /**
     * 登入、換發與登出 API 忽略請求帶來的 Access Token。
     *
     * @return Token 的取得方式
     */
    private static BearerTokenResolver bearerTokenResolver() {
        DefaultBearerTokenResolver resolver = new DefaultBearerTokenResolver();
        RequestMatcher authMatcher =
                new OrRequestMatcher(
                        Arrays.stream(PUBLIC_AUTH_PATHS)
                                .<RequestMatcher>map(path ->
                                        PathPatternRequestMatcher.pathPattern(
                                                HttpMethod.POST, path))
                                .toList());
        return request -> authMatcher.matches(request) ? null : resolver.resolve(request);
    }

    /**
     * 將設定的金鑰文字轉換為 HMAC-SHA256 金鑰。
     *
     * @param properties JWT 設定
     * @return 簽章金鑰
     */
    private static SecretKey secretKey(JwtProperties properties) {
        return new SecretKeySpec(
                properties.getSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }
}
