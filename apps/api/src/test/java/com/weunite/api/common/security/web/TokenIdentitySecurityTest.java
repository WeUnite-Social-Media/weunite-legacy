package com.weunite.api.common.security.web;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.weunite.api.follow.service.FollowService;
import com.weunite.api.notifications.dto.UnreadNotificationCountDTO;
import com.weunite.api.notifications.service.NotificationService;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class TokenIdentitySecurityTest {

  @Autowired private MockMvc mockMvc;

  @Autowired private JwtAuthenticationConverter jwtAuthenticationConverter;

  @MockitoBean private NotificationService notificationService;

  @MockitoBean private FollowService followService;

  /** A token as JwtService issues it, run through the application's own authority mapping. */
  private JwtRequestPostProcessor token(String userId, Object roles) {
    return jwt()
        .jwt(jwt -> jwt.claim("id", userId).claim("role", roles))
        .authorities(jwt -> jwtAuthenticationConverter.convert(jwt).getAuthorities());
  }

  @Test
  @DisplayName("Should take the caller's id from the token on /me routes")
  void meRoutesUseTokenIdentity() throws Exception {
    when(notificationService.getUnreadCount(42L)).thenReturn(new UnreadNotificationCountDTO(7L));

    mockMvc
        .perform(get("/api/notifications/me/unread-count").with(token("42", List.of("BASIC"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.unreadCount").value(7));

    verify(notificationService).getUnreadCount(42L);
  }

  @Test
  @DisplayName("Should act for the token's user when the path names only the other party")
  void followRoutesUseTokenIdentity() throws Exception {
    mockMvc
        .perform(put("/api/follow/accept/5").with(token("42", List.of("BASIC"))))
        .andExpect(status().isOk());
    verify(followService).acceptFollowRequest(5L, 42L);

    mockMvc
        .perform(post("/api/follow/followAndUnfollow/9").with(token("42", List.of("BASIC"))))
        .andExpect(status().isOk());
    verify(followService).followAndUnfollow(42L, 9L);
  }

  @Test
  @DisplayName("Should reject anonymous callers on /me routes")
  void meRoutesRequireAuthentication() throws Exception {
    mockMvc.perform(get("/api/notifications/me")).andExpect(status().isUnauthorized());
    mockMvc.perform(get("/api/user/me")).andExpect(status().isUnauthorized());
    mockMvc.perform(put("/api/follow/accept/5")).andExpect(status().isUnauthorized());
  }

  @Test
  @DisplayName("Should still reject a deprecated route whose path id is not the caller's")
  void deprecatedRoutesRejectOtherUsersId() throws Exception {
    mockMvc
        .perform(get("/api/notifications/user/99/unread-count").with(token("42", List.of("BASIC"))))
        .andExpect(status().isForbidden());
    verify(notificationService, never()).getUnreadCount(ArgumentMatchers.anyLong());
  }

  @Test
  @DisplayName("Should grant admin routes only to the exact ADMIN role")
  void adminRoleMatchIsExact() throws Exception {
    mockMvc
        .perform(get("/api/admin/stats").with(token("1", List.of("SUBADMIN"))))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(get("/api/admin/stats").with(token("1", List.of("NOT_ADMIN"))))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(get("/api/admin/stats").with(token("1", List.of("admin"))))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(get("/api/reports/pending").with(token("1", List.of("SUBADMIN"))))
        .andExpect(status().isForbidden());

    mockMvc
        .perform(get("/api/admin/stats").with(token("1", List.of("BASIC", "ADMIN"))))
        .andExpect(status().isOk());
    mockMvc
        .perform(get("/api/reports/pending").with(token("1", List.of("ADMIN"))))
        .andExpect(status().isOk());
  }
}
