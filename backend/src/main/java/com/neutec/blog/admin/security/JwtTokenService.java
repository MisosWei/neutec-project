package com.neutec.blog.admin.security;

import com.neutec.blog.admin.config.JwtProperties;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/** 簽發 Access Token。 */
@Service
@RequiredArgsConstructor
public class JwtTokenService {

    private final JwtEncoder jwtEncoder;
    private final JwtProperties properties;

    /**
     * 簽發以使用者 ID 為 {@code sub} 的 JWT。
     *
     * @param userId 使用者 ID
     * @return JWT 字串
     */
    public String issue(Long userId) {
        Instant now = Instant.now();
        JwtClaimsSet claims =
                JwtClaimsSet.builder()
                        .subject(String.valueOf(userId))
                        .issuedAt(now)
                        .expiresAt(now.plus(properties.getExpiration()))
                        .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    /**
     * Token 有效秒數。
     *
     * @return 秒數
     */
    public long expiresInSeconds() {
        return properties.getExpiration().toSeconds();
    }
}
