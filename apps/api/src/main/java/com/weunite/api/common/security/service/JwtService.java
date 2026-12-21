package com.weunite.api.common.security.service;

import com.weunite.api.common.config.JwtConfig;
import com.weunite.api.users.domain.User;
import java.time.Instant;
import java.util.stream.Collectors;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

  private final JwtEncoder jwtEncoder;
  private final JwtDecoder jwtDecoder;

  private static final Long DEFAULT_TOKEN_EXPIRATION_MILLIS = 15 * 24 * 60 * 60 * 1000L;

  public JwtService(JwtEncoder jwtEncoder, JwtDecoder jwtDecoder) {
    this.jwtEncoder = jwtEncoder;
    this.jwtDecoder = jwtDecoder;
  }

  public String generateToken(User user) {
    return generateToken(user, DEFAULT_TOKEN_EXPIRATION_MILLIS);
  }

  public String generateToken(User user, Long expirationInMillis) {
    Instant now = Instant.now();

    JwtClaimsSet claims =
        JwtClaimsSet.builder()
            .issuer("weunite")
            .subject(user.getUsername())
            .claims(
                userClaims -> {
                  userClaims.put(
                      JwtConfig.ROLE_CLAIM,
                      user.getRole().stream()
                          .map(role -> role.getName())
                          .collect(Collectors.toList()));
                  userClaims.put("id", user.getId().toString());
                })
            .issuedAt(now)
            .expiresAt(now.plusMillis(expirationInMillis))
            .build();

    return jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();
  }

  public Long getDefaultTokenExpirationTime() {
    return DEFAULT_TOKEN_EXPIRATION_MILLIS;
  }
}
