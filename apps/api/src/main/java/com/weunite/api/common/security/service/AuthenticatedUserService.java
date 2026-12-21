package com.weunite.api.common.security.service;

import com.weunite.api.common.exception.ForbiddenException;
import com.weunite.api.common.exception.UnauthorizedException;
import com.weunite.api.users.domain.Role;
import com.weunite.api.users.domain.User;
import com.weunite.api.users.repository.UserRepository;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

@Service
public class AuthenticatedUserService {

  private final UserRepository userRepository;

  public AuthenticatedUserService(UserRepository userRepository) {
    this.userRepository = userRepository;
  }

  public Long requireMatchingUserId(Jwt jwt, Long requestedUserId) {
    Long authenticatedUserId = requireUserId(jwt);

    if (!authenticatedUserId.equals(requestedUserId)) {
      throw new ForbiddenException("Acao nao permitida para outro usuario");
    }

    return authenticatedUserId;
  }

  /**
   * For legacy requests that may still send the caller's id in a query parameter or body: the
   * token's id is used, and an id that was sent must match it.
   */
  public Long requireMatchingUserIdIfPresent(Jwt jwt, Long requestedUserId) {
    return requestedUserId == null
        ? requireUserId(jwt)
        : requireMatchingUserId(jwt, requestedUserId);
  }

  public String requireMatchingUsername(Jwt jwt, String requestedUsername) {
    String authenticatedUsername = requireUsername(requireUserId(jwt));

    if (!authenticatedUsername.equalsIgnoreCase(requestedUsername)) {
      throw new ForbiddenException("Acao nao permitida para outro usuario");
    }

    return authenticatedUsername;
  }

  /**
   * Current username of the authenticated user. Looked up by id rather than read from the token
   * subject, because the username can change after the token was issued.
   */
  public String requireUsername(Long authenticatedUserId) {
    return userRepository
        .findById(authenticatedUserId)
        .map(User::getUsername)
        .orElseThrow(() -> new UnauthorizedException("Usuario autenticado nao encontrado"));
  }

  public Long requireUserId(Jwt jwt) {
    if (jwt == null) {
      throw new UnauthorizedException("Usuario autenticado nao encontrado");
    }

    Long userId = extractClaimAsLong(jwt, "id");
    if (userId != null) {
      return userId;
    }

    userId = extractClaimAsLong(jwt, "userId");
    if (userId != null) {
      return userId;
    }

    userId = extractClaimAsLong(jwt, "user_id");
    if (userId != null) {
      return userId;
    }

    throw new UnauthorizedException("Token sem identificador de usuario");
  }

  /**
   * For STOMP messages: the user id stored in the session at CONNECT must match the id the payload
   * acts for, so a client cannot send or mark messages as read on behalf of someone else.
   */
  public Long requireMatchingSessionUserId(
      SimpMessageHeaderAccessor headerAccessor, Long requestedUserId) {
    Object sessionUserId =
        headerAccessor != null && headerAccessor.getSessionAttributes() != null
            ? headerAccessor.getSessionAttributes().get("userId")
            : null;

    Long authenticatedUserId = null;
    if (sessionUserId instanceof Number number) {
      authenticatedUserId = number.longValue();
    } else if (sessionUserId instanceof String value && !value.isBlank()) {
      try {
        authenticatedUserId = Long.parseLong(value);
      } catch (NumberFormatException exception) {
        throw new UnauthorizedException("Identificador invalido na sessao websocket");
      }
    }

    if (authenticatedUserId == null) {
      throw new UnauthorizedException("Usuario autenticado nao encontrado na sessao websocket");
    }

    if (!authenticatedUserId.equals(requestedUserId)) {
      throw new UnauthorizedException("Acao nao permitida para outro usuario");
    }

    return authenticatedUserId;
  }

  public Long getUserIdOrNull(Jwt jwt) {
    if (jwt == null) {
      return null;
    }

    return requireUserId(jwt);
  }

  public Long requireAdminUserId(Jwt jwt) {
    Long authenticatedUserId = requireUserId(jwt);
    User user =
        userRepository
            .findByIdWithRoles(authenticatedUserId)
            .orElseThrow(() -> new UnauthorizedException("Usuario autenticado nao encontrado"));

    boolean isAdmin =
        user.getRole().stream().map(Role::getName).anyMatch("ADMIN"::equalsIgnoreCase);

    if (!isAdmin) {
      throw new ForbiddenException("Acao restrita a administradores");
    }

    return authenticatedUserId;
  }

  private Long extractClaimAsLong(Jwt jwt, String claimName) {
    Object claimValue = jwt.getClaim(claimName);
    if (claimValue == null) {
      return null;
    }

    try {
      if (claimValue instanceof Number number) {
        return number.longValue();
      }

      if (claimValue instanceof String value && !value.isBlank()) {
        return Long.parseLong(value);
      }
    } catch (NumberFormatException exception) {
      throw new UnauthorizedException("Token com identificador de usuario invalido");
    }

    throw new UnauthorizedException("Token com identificador de usuario invalido");
  }
}
