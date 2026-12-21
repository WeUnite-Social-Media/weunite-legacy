package com.weunite.api.notifications.controller;

import com.weunite.api.common.security.service.AuthenticatedUserService;
import com.weunite.api.common.security.web.CurrentUserId;
import com.weunite.api.notifications.dto.NotificationDTO;
import com.weunite.api.notifications.dto.NotificationPageDTO;
import com.weunite.api.notifications.dto.UnreadNotificationCountDTO;
import com.weunite.api.notifications.service.NotificationService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

  private final NotificationService notificationService;
  private final AuthenticatedUserService authenticatedUserService;

  public NotificationController(
      NotificationService notificationService, AuthenticatedUserService authenticatedUserService) {
    this.notificationService = notificationService;
    this.authenticatedUserService = authenticatedUserService;
  }

  /**
   * @deprecated Use {@code GET /api/notifications/me}; the caller's id now comes from the token.
   */
  @Deprecated
  @GetMapping("/user/{userId}")
  public ResponseEntity<List<NotificationDTO>> getUserNotifications(
      @AuthenticationPrincipal Jwt jwt, @PathVariable Long userId) {
    Long authenticatedUserId = authenticatedUserService.requireMatchingUserId(jwt, userId);
    List<NotificationDTO> notifications =
        notificationService.getUserNotifications(authenticatedUserId);
    return ResponseEntity.ok(notifications);
  }

  /**
   * @deprecated Use {@code GET /api/notifications/me/page}; the caller's id now comes from the
   *     token.
   */
  @Deprecated
  @GetMapping("/user/{userId}/page")
  public ResponseEntity<NotificationPageDTO> getUserNotificationsPage(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable Long userId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    Long authenticatedUserId = authenticatedUserService.requireMatchingUserId(jwt, userId);
    NotificationPageDTO notifications =
        notificationService.getUserNotificationsPage(authenticatedUserId, page, size);
    return ResponseEntity.ok(notifications);
  }

  /**
   * @deprecated Use {@code GET /api/notifications/me/unread-count}; the caller's id now comes from
   *     the token.
   */
  @Deprecated
  @GetMapping("/user/{userId}/unread-count")
  public ResponseEntity<UnreadNotificationCountDTO> getUnreadCount(
      @AuthenticationPrincipal Jwt jwt, @PathVariable Long userId) {
    Long authenticatedUserId = authenticatedUserService.requireMatchingUserId(jwt, userId);
    UnreadNotificationCountDTO unreadCount =
        notificationService.getUnreadCount(authenticatedUserId);
    return ResponseEntity.ok(unreadCount);
  }

  @PutMapping("/{notificationId}/read")
  public ResponseEntity<Void> markAsRead(
      @AuthenticationPrincipal Jwt jwt, @PathVariable Long notificationId) {
    Long authenticatedUserId = authenticatedUserService.requireUserId(jwt);
    notificationService.markAsRead(authenticatedUserId, notificationId);
    return ResponseEntity.ok().build();
  }

  /**
   * @deprecated Use {@code PUT /api/notifications/me/read-all}; the caller's id now comes from the
   *     token.
   */
  @Deprecated
  @PutMapping("/user/{userId}/read-all")
  public ResponseEntity<Void> markAllAsRead(
      @AuthenticationPrincipal Jwt jwt, @PathVariable Long userId) {
    Long authenticatedUserId = authenticatedUserService.requireMatchingUserId(jwt, userId);
    notificationService.markAllAsRead(authenticatedUserId);
    return ResponseEntity.ok().build();
  }

  @DeleteMapping("/{notificationId}")
  public ResponseEntity<Void> deleteNotification(
      @AuthenticationPrincipal Jwt jwt, @PathVariable Long notificationId) {
    Long authenticatedUserId = authenticatedUserService.requireUserId(jwt);
    notificationService.deleteNotification(authenticatedUserId, notificationId);
    return ResponseEntity.ok().build();
  }

  @PreAuthorize("isAuthenticated()")
  @GetMapping("/me")
  public ResponseEntity<List<NotificationDTO>> getMyNotifications(@CurrentUserId Long userId) {
    return ResponseEntity.ok(notificationService.getUserNotifications(userId));
  }

  @PreAuthorize("isAuthenticated()")
  @GetMapping("/me/page")
  public ResponseEntity<NotificationPageDTO> getMyNotificationsPage(
      @CurrentUserId Long userId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return ResponseEntity.ok(notificationService.getUserNotificationsPage(userId, page, size));
  }

  @PreAuthorize("isAuthenticated()")
  @GetMapping("/me/unread-count")
  public ResponseEntity<UnreadNotificationCountDTO> getMyUnreadCount(@CurrentUserId Long userId) {
    return ResponseEntity.ok(notificationService.getUnreadCount(userId));
  }

  @PreAuthorize("isAuthenticated()")
  @PutMapping("/me/read-all")
  public ResponseEntity<Void> markAllMyNotificationsAsRead(@CurrentUserId Long userId) {
    notificationService.markAllAsRead(userId);
    return ResponseEntity.ok().build();
  }
}
