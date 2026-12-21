package com.weunite.api.posts.controller;

import com.weunite.api.common.response.ResponseDTO;
import com.weunite.api.common.security.service.AuthenticatedUserService;
import com.weunite.api.common.security.web.CurrentUserId;
import com.weunite.api.posts.dto.CommentDTO;
import com.weunite.api.posts.dto.CommentPageDTO;
import com.weunite.api.posts.dto.CommentRequestDTO;
import com.weunite.api.posts.service.CommentService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/comment")
@Validated
public class CommentController {

  private final CommentService commentService;
  private final AuthenticatedUserService authenticatedUserService;

  public CommentController(
      CommentService commentService, AuthenticatedUserService authenticatedUserService) {
    this.commentService = commentService;
    this.authenticatedUserService = authenticatedUserService;
  }

  private Long viewerId(Jwt jwt) {
    return authenticatedUserService.getUserIdOrNull(jwt);
  }

  /** The {@code userId} parameter is optional and deprecated: the token identifies the author. */
  @PreAuthorize("isAuthenticated()")
  @PostMapping("/create")
  public ResponseEntity<ResponseDTO<CommentDTO>> createComment(
      @AuthenticationPrincipal Jwt jwt,
      @RequestParam(required = false) Long userId,
      @RequestParam Long postId,
      @Valid @RequestBody CommentRequestDTO commentRequestDTO) {
    Long authenticatedUserId = authenticatedUserService.requireMatchingUserIdIfPresent(jwt, userId);
    ResponseDTO<CommentDTO> commentDTO =
        commentService.createComment(authenticatedUserId, postId, commentRequestDTO);
    return ResponseEntity.status(HttpStatus.OK).body(commentDTO);
  }

  @GetMapping("/get/{postId}")
  public ResponseEntity<List<CommentDTO>> getCommentsByPost(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable Long postId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size) {
    List<CommentDTO> comments = commentService.getCommentsByPost(postId, viewerId(jwt), page, size);
    return ResponseEntity.status(HttpStatus.OK).body(comments);
  }

  @GetMapping("/get/{postId}/page")
  public ResponseEntity<CommentPageDTO> getCommentsPageByPost(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable Long postId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size) {
    CommentPageDTO comments =
        commentService.getCommentsPageByPost(postId, viewerId(jwt), page, size);
    return ResponseEntity.status(HttpStatus.OK).body(comments);
  }

  @GetMapping("/get/user/{userId}")
  public ResponseEntity<List<CommentDTO>> getCommentsByUser(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable Long userId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size) {
    List<CommentDTO> comments = commentService.getCommentsByUser(userId, viewerId(jwt), page, size);
    return ResponseEntity.status(HttpStatus.OK).body(comments);
  }

  @GetMapping("/get/detail/{commentId}")
  public ResponseEntity<ResponseDTO<CommentDTO>> getCommentById(@PathVariable Long commentId) {
    CommentDTO comment = commentService.getCommentById(commentId);
    return ResponseEntity.status(HttpStatus.OK)
        .body(new ResponseDTO<>("Comentário consultado com sucesso!", comment));
  }

  /**
   * @deprecated Use {@code PUT /api/comment/update/{commentId}}; the caller's id now comes from the
   *     token.
   */
  @Deprecated
  @PutMapping("/update/{userId}/{commentId}")
  public ResponseEntity<ResponseDTO<CommentDTO>> updatePost(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable Long userId,
      @PathVariable Long commentId,
      @RequestPart("comment") @Valid CommentRequestDTO comment,
      @RequestPart(value = "image", required = false) MultipartFile image) {
    Long authenticatedUserId = authenticatedUserService.requireMatchingUserId(jwt, userId);
    ResponseDTO<CommentDTO> updatedComment =
        commentService.updateComment(authenticatedUserId, commentId, comment, image);
    return ResponseEntity.status(HttpStatus.OK).body(updatedComment);
  }

  /**
   * @deprecated Use {@code DELETE /api/comment/delete/{commentId}}; the caller's id now comes from
   *     the token.
   */
  @Deprecated
  @DeleteMapping("/delete/{userId}/{commentId}")
  public ResponseEntity<ResponseDTO<CommentDTO>> deleteComment(
      @AuthenticationPrincipal Jwt jwt, @PathVariable Long userId, @PathVariable Long commentId) {
    Long authenticatedUserId = authenticatedUserService.requireMatchingUserId(jwt, userId);
    ResponseDTO<CommentDTO> post = commentService.deleteComment(authenticatedUserId, commentId);
    return ResponseEntity.status(HttpStatus.OK).body(post);
  }

  @PreAuthorize("isAuthenticated()")
  @PutMapping("/update/{commentId}")
  public ResponseEntity<ResponseDTO<CommentDTO>> updateMyComment(
      @CurrentUserId Long userId,
      @PathVariable Long commentId,
      @RequestPart("comment") @Valid CommentRequestDTO comment,
      @RequestPart(value = "image", required = false) MultipartFile image) {
    return ResponseEntity.ok(commentService.updateComment(userId, commentId, comment, image));
  }

  @PreAuthorize("isAuthenticated()")
  @DeleteMapping("/delete/{commentId}")
  public ResponseEntity<ResponseDTO<CommentDTO>> deleteMyComment(
      @CurrentUserId Long userId, @PathVariable Long commentId) {
    return ResponseEntity.ok(commentService.deleteComment(userId, commentId));
  }
}
