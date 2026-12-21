package com.weunite.api.chat.controller;

import com.weunite.api.chat.dto.MarkMessagesAsReadRequestDTO;
import com.weunite.api.chat.dto.MessageDTO;
import com.weunite.api.chat.dto.SendMessageRequestDTO;
import com.weunite.api.chat.service.MessageService;
import com.weunite.api.common.security.service.AuthenticatedUserService;
import com.weunite.api.common.storage.service.CloudinaryService;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

@Controller
@RequiredArgsConstructor
@RequestMapping("/api")
public class ChatController {

  private final MessageService messageService;
  private final SimpMessagingTemplate messagingTemplate;
  private final AuthenticatedUserService authenticatedUserService;
  private final CloudinaryService cloudinaryService;

  @MessageMapping("/chat.sendMessage")
  public void sendMessage(
      @Payload @Valid SendMessageRequestDTO request, SimpMessageHeaderAccessor headerAccessor) {
    authenticatedUserService.requireMatchingSessionUserId(headerAccessor, request.senderId());
    MessageDTO messageDTO = messageService.sendMessage(request);

    messagingTemplate.convertAndSend("/topic/conversation/" + request.conversationId(), messageDTO);
  }

  @MessageMapping("/chat.markAsRead")
  public void markAsRead(
      @Payload @Valid MarkMessagesAsReadRequestDTO request,
      SimpMessageHeaderAccessor headerAccessor) {
    authenticatedUserService.requireMatchingSessionUserId(headerAccessor, request.userId());
    messageService.markMessagesAsRead(request.conversationId(), request.userId());

    messagingTemplate.convertAndSend(
        "/topic/conversation/" + request.conversationId() + "/read", request.userId());
  }

  @PreAuthorize("isAuthenticated()")
  @DeleteMapping("/messages/{messageId}")
  @ResponseBody
  public ResponseEntity<Map<String, Object>> deleteMessage(
      @AuthenticationPrincipal Jwt jwt, @PathVariable Long messageId) {
    Long authenticatedUserId = authenticatedUserService.requireUserId(jwt);
    MessageDTO deletedMessage = messageService.deleteMessage(messageId, authenticatedUserId);

    Map<String, Object> deleteEvent =
        Map.of(
            "type",
            "DELETE",
            "messageId",
            messageId,
            "forEveryone",
            true,
            "userId",
            authenticatedUserId);

    messagingTemplate.convertAndSend(
        "/topic/conversation/" + deletedMessage.conversationId(), deleteEvent);

    return ResponseEntity.ok(Map.of("success", true));
  }

  /** The {@code userId} parameter is optional and deprecated: the token identifies the editor. */
  @PreAuthorize("isAuthenticated()")
  @PutMapping("/messages/{messageId}")
  @ResponseBody
  public ResponseEntity<MessageDTO> editMessage(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable Long messageId,
      @RequestParam(required = false) Long userId,
      @RequestParam String content) {
    Long authenticatedUserId = authenticatedUserService.requireMatchingUserIdIfPresent(jwt, userId);
    MessageDTO editedMessage = messageService.editMessage(messageId, authenticatedUserId, content);

    messagingTemplate.convertAndSend(
        "/topic/conversation/" + editedMessage.conversationId(), editedMessage);

    return ResponseEntity.ok(editedMessage);
  }

  /** The {@code senderId} parameter is optional and deprecated: the token identifies the sender. */
  @PreAuthorize("isAuthenticated()")
  @PostMapping("/messages/upload")
  @ResponseBody
  public ResponseEntity<?> uploadFile(
      @AuthenticationPrincipal Jwt jwt,
      @RequestParam("file") MultipartFile file,
      @RequestParam("conversationId") Long conversationId,
      @RequestParam(value = "senderId", required = false) Long requestedSenderId) {
    try {
      Long senderId =
          authenticatedUserService.requireMatchingUserIdIfPresent(jwt, requestedSenderId);

      if (file.isEmpty()) {
        return ResponseEntity.badRequest().body(Map.of("error", "Arquivo vazio"));
      }

      if (file.getSize() > 10 * 1024 * 1024) {
        return ResponseEntity.badRequest()
            .body(Map.of("error", "Arquivo muito grande. Maximo 10MB"));
      }

      String fileUrl = cloudinaryService.uploadChatAttachment(file, conversationId, senderId);
      String contentType = file.getContentType();
      String fileType = contentType != null && contentType.startsWith("image/") ? "IMAGE" : "FILE";

      return ResponseEntity.ok(Map.of("fileUrl", fileUrl, "fileType", fileType));
    } catch (Exception e) {
      return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }
  }
}
