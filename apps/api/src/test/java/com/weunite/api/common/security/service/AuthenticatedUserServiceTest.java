package com.weunite.api.common.security.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import com.weunite.api.common.exception.ForbiddenException;
import com.weunite.api.common.exception.UnauthorizedException;
import com.weunite.api.users.domain.Role;
import com.weunite.api.users.domain.User;
import com.weunite.api.users.repository.UserRepository;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.security.oauth2.jwt.Jwt;

@ExtendWith(MockitoExtension.class)
class AuthenticatedUserServiceTest {

  @Mock private UserRepository userRepository;

  private AuthenticatedUserService authenticatedUserService;

  @Test
  @DisplayName("Should resolve authenticated user id from the token claims")
  void requireUserIdReadsIdClaim() {
    authenticatedUserService = new AuthenticatedUserService(userRepository);

    Jwt jwt =
        Jwt.withTokenValue("token")
            .header("alg", "none")
            .subject("test-user")
            .claim("id", "15")
            .build();

    Long result = authenticatedUserService.requireUserId(jwt);

    assertEquals(15L, result);
  }

  @Test
  @DisplayName("Should reject mismatched user ids")
  void requireMatchingUserIdRejectsMismatch() {
    authenticatedUserService = new AuthenticatedUserService(userRepository);

    Jwt jwt =
        Jwt.withTokenValue("token")
            .header("alg", "none")
            .subject("test-user")
            .claim("id", "15")
            .build();

    ForbiddenException exception =
        assertThrows(
            ForbiddenException.class,
            () -> authenticatedUserService.requireMatchingUserId(jwt, 20L));

    assertEquals("Acao nao permitida para outro usuario", exception.getMessage());
  }

  @Test
  @DisplayName("Should validate mutation usernames against the authenticated user id")
  void requireMatchingUsernameUsesAuthenticatedUserId() {
    authenticatedUserService = new AuthenticatedUserService(userRepository);

    Jwt jwt =
        Jwt.withTokenValue("token")
            .header("alg", "none")
            .subject("stale-username")
            .claim("id", "15")
            .build();

    User user = new User();
    user.setId(15L);
    user.setUsername("current-username");

    when(userRepository.findById(15L)).thenReturn(Optional.of(user));

    String result = authenticatedUserService.requireMatchingUsername(jwt, "current-username");

    assertEquals("current-username", result);
  }

  @Test
  @DisplayName("Should reject mutation usernames owned by another user")
  void requireMatchingUsernameRejectsMismatch() {
    authenticatedUserService = new AuthenticatedUserService(userRepository);

    Jwt jwt =
        Jwt.withTokenValue("token")
            .header("alg", "none")
            .subject("test-user")
            .claim("id", "15")
            .build();

    User user = new User();
    user.setId(15L);
    user.setUsername("authenticated-user");

    when(userRepository.findById(15L)).thenReturn(Optional.of(user));

    ForbiddenException exception =
        assertThrows(
            ForbiddenException.class,
            () -> authenticatedUserService.requireMatchingUsername(jwt, "other-user"));

    assertEquals("Acao nao permitida para outro usuario", exception.getMessage());
  }

  @Test
  @DisplayName("Should require admin role for admin-only actions")
  void requireAdminUserIdRejectsNonAdminUser() {
    authenticatedUserService = new AuthenticatedUserService(userRepository);

    Jwt jwt =
        Jwt.withTokenValue("token")
            .header("alg", "none")
            .subject("test-user")
            .claim("id", "15")
            .build();

    User user = new User();
    user.setId(15L);
    user.setRole(java.util.Set.of(new Role(4L, "ATHLETE")));

    when(userRepository.findByIdWithRoles(15L)).thenReturn(Optional.of(user));

    ForbiddenException exception =
        assertThrows(
            ForbiddenException.class, () -> authenticatedUserService.requireAdminUserId(jwt));

    assertEquals("Acao restrita a administradores", exception.getMessage());
  }

  @Test
  @DisplayName("Should accept websocket payloads that name the session's own user")
  void requireMatchingSessionUserIdAcceptsOwnId() {
    authenticatedUserService = new AuthenticatedUserService(userRepository);

    assertEquals(
        5L, authenticatedUserService.requireMatchingSessionUserId(sessionWithUserId(5L), 5L));
    assertEquals(
        5L, authenticatedUserService.requireMatchingSessionUserId(sessionWithUserId("5"), 5L));
  }

  @Test
  @DisplayName("Should reject websocket payloads sent on behalf of another user")
  void requireMatchingSessionUserIdRejectsOtherUsers() {
    authenticatedUserService = new AuthenticatedUserService(userRepository);

    assertThrows(
        UnauthorizedException.class,
        () -> authenticatedUserService.requireMatchingSessionUserId(sessionWithUserId(5L), 6L));
    assertThrows(
        UnauthorizedException.class,
        () -> authenticatedUserService.requireMatchingSessionUserId(sessionWithUserId(null), 5L));
    assertThrows(
        UnauthorizedException.class,
        () -> authenticatedUserService.requireMatchingSessionUserId(null, 5L));
  }

  private static SimpMessageHeaderAccessor sessionWithUserId(Object userId) {
    SimpMessageHeaderAccessor accessor = SimpMessageHeaderAccessor.create();
    Map<String, Object> attributes = new HashMap<>();
    attributes.put("userId", userId);
    accessor.setSessionAttributes(attributes);
    return accessor;
  }

  @Test
  @DisplayName("Should fall back to the token id when no legacy id is sent, and check it when sent")
  void requireMatchingUserIdIfPresentUsesTokenId() {
    authenticatedUserService = new AuthenticatedUserService(userRepository);

    Jwt jwt =
        Jwt.withTokenValue("token")
            .header("alg", "none")
            .subject("test-user")
            .claim("id", "15")
            .build();

    assertEquals(15L, authenticatedUserService.requireMatchingUserIdIfPresent(jwt, null));
    assertEquals(15L, authenticatedUserService.requireMatchingUserIdIfPresent(jwt, 15L));
    assertThrows(
        ForbiddenException.class,
        () -> authenticatedUserService.requireMatchingUserIdIfPresent(jwt, 16L));
  }
}
