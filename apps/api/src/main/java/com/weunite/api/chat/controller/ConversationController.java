package com.weunite.api.chat.controller;

import com.weunite.api.chat.dto.ConversationDTO;
import com.weunite.api.chat.dto.CreateConversationRequestDTO;
import com.weunite.api.chat.dto.MessageDTO;
import com.weunite.api.chat.service.ConversationService;
import com.weunite.api.chat.service.MessageService;
import com.weunite.api.common.security.service.AuthenticatedUserService;
import com.weunite.api.common.security.web.CurrentUserId;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/conversations")
@Validated
@RequiredArgsConstructor
public class ConversationController {

  private final ConversationService conversationService;
  private final MessageService messageService;
  private final AuthenticatedUserService authenticatedUserService;

  @PreAuthorize("isAuthenticated()")
  @PostMapping("/create")
  public ResponseEntity<ConversationDTO> createConversation(
      @AuthenticationPrincipal Jwt jwt, @RequestBody @Valid CreateConversationRequestDTO request) {
    Long initiatorUserId =
        authenticatedUserService.requireMatchingUserIdIfPresent(jwt, request.initiatorUserId());
    ConversationDTO conversation =
        conversationService.createConversation(
            new CreateConversationRequestDTO(initiatorUserId, request.participantIds()));
    return ResponseEntity.status(HttpStatus.CREATED).body(conversation);
  }

  /**
   * @deprecated Use {@code GET /api/conversations/me}; the caller's id now comes from the token.
   */
  @Deprecated
  @GetMapping("/user/{userId}")
  public ResponseEntity<List<ConversationDTO>> getUserConversations(
      @AuthenticationPrincipal Jwt jwt, @PathVariable Long userId) {
    authenticatedUserService.requireMatchingUserId(jwt, userId);
    List<ConversationDTO> conversations = conversationService.getUserConversations(userId);
    return ResponseEntity.ok(conversations);
  }

  /**
   * @deprecated Use {@code GET /api/conversations/{conversationId}}; the caller's id now comes from
   *     the token.
   */
  @Deprecated
  @GetMapping("/{conversationId}/user/{userId}")
  public ResponseEntity<ConversationDTO> getConversation(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable Long conversationId,
      @PathVariable Long userId) {
    authenticatedUserService.requireMatchingUserId(jwt, userId);
    ConversationDTO conversation = conversationService.getConversationById(conversationId, userId);
    return ResponseEntity.ok(conversation);
  }

  /**
   * @deprecated Use {@code GET /api/conversations/{conversationId}/messages}; the caller's id now
   *     comes from the token.
   */
  @Deprecated
  @GetMapping("/{conversationId}/messages/{userId}")
  public ResponseEntity<List<MessageDTO>> getConversationMessages(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable Long conversationId,
      @PathVariable Long userId) {
    authenticatedUserService.requireMatchingUserId(jwt, userId);
    List<MessageDTO> messages = messageService.getConversationMessages(conversationId, userId);
    return ResponseEntity.ok(messages);
  }

  /**
   * @deprecated Use {@code GET /api/conversations/messages/search}; the caller's id now comes from
   *     the token.
   */
  @Deprecated
  @GetMapping("/messages/search/{userId}")
  public ResponseEntity<List<MessageDTO>> searchMessages(
      @AuthenticationPrincipal Jwt jwt, @PathVariable Long userId, @RequestParam String query) {
    authenticatedUserService.requireMatchingUserId(jwt, userId);
    List<MessageDTO> messages = messageService.searchMessages(userId, query);
    return ResponseEntity.ok(messages);
  }

  /**
   * @deprecated Use {@code PUT /api/conversations/{conversationId}/read}; the caller's id now comes
   *     from the token.
   */
  @Deprecated
  @PutMapping("/{conversationId}/read/{userId}")
  public ResponseEntity<Void> markMessagesAsRead(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable Long conversationId,
      @PathVariable Long userId) {
    authenticatedUserService.requireMatchingUserId(jwt, userId);
    messageService.markMessagesAsRead(conversationId, userId);
    return ResponseEntity.noContent().build();
  }

  @PreAuthorize("isAuthenticated()")
  @GetMapping("/me")
  public ResponseEntity<List<ConversationDTO>> getMyConversations(@CurrentUserId Long userId) {
    return ResponseEntity.ok(conversationService.getUserConversations(userId));
  }

  @PreAuthorize("isAuthenticated()")
  @GetMapping("/{conversationId}")
  public ResponseEntity<ConversationDTO> getMyConversation(
      @CurrentUserId Long userId, @PathVariable Long conversationId) {
    return ResponseEntity.ok(conversationService.getConversationById(conversationId, userId));
  }

  @PreAuthorize("isAuthenticated()")
  @GetMapping("/{conversationId}/messages")
  public ResponseEntity<List<MessageDTO>> getMyConversationMessages(
      @CurrentUserId Long userId, @PathVariable Long conversationId) {
    return ResponseEntity.ok(messageService.getConversationMessages(conversationId, userId));
  }

  @PreAuthorize("isAuthenticated()")
  @GetMapping("/messages/search")
  public ResponseEntity<List<MessageDTO>> searchMyMessages(
      @CurrentUserId Long userId, @RequestParam String query) {
    return ResponseEntity.ok(messageService.searchMessages(userId, query));
  }

  @PreAuthorize("isAuthenticated()")
  @PutMapping("/{conversationId}/read")
  public ResponseEntity<Void> markMyMessagesAsRead(
      @CurrentUserId Long userId, @PathVariable Long conversationId) {
    messageService.markMessagesAsRead(conversationId, userId);
    return ResponseEntity.noContent().build();
  }
}
