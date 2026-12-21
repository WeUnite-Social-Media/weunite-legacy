package com.weunite.api.posts.controller;

import com.weunite.api.common.response.ResponseDTO;
import com.weunite.api.common.security.service.AuthenticatedUserService;
import com.weunite.api.common.security.web.CurrentUserId;
import com.weunite.api.posts.dto.FeedPostSummaryDTO;
import com.weunite.api.posts.dto.PostDTO;
import com.weunite.api.posts.dto.PostRequestDTO;
import com.weunite.api.posts.dto.RepostDTO;
import com.weunite.api.posts.service.PostService;
import com.weunite.api.posts.service.RepostService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/posts")
@Validated
public class PostController {

  private final PostService postService;
  private final RepostService repostService;
  private final AuthenticatedUserService authenticatedUserService;

  public PostController(
      PostService postService,
      RepostService repostService,
      AuthenticatedUserService authenticatedUserService) {
    this.postService = postService;
    this.repostService = repostService;
    this.authenticatedUserService = authenticatedUserService;
  }

  /**
   * @deprecated Use {@code POST /api/posts/create}; the caller's id now comes from the token.
   */
  @Deprecated
  @PostMapping(value = "/create/{userId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<ResponseDTO<PostDTO>> createPost(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable Long userId,
      @RequestPart("post") @Valid PostRequestDTO post,
      @RequestPart(value = "image", required = false) MultipartFile image) {
    Long authenticatedUserId = authenticatedUserService.requireMatchingUserId(jwt, userId);
    ResponseDTO<PostDTO> createdPost = postService.createPost(authenticatedUserId, post, image);
    return ResponseEntity.status(HttpStatus.OK).body(createdPost);
  }

  /**
   * @deprecated Use {@code PUT /api/posts/update/{postId}}; the caller's id now comes from the
   *     token.
   */
  @Deprecated
  @PutMapping("/update/{userId}/{postId}")
  public ResponseEntity<ResponseDTO<PostDTO>> updatePost(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable Long userId,
      @PathVariable Long postId,
      @RequestPart("post") @Valid PostRequestDTO post,
      @RequestPart(value = "image", required = false) MultipartFile image) {
    Long authenticatedUserId = authenticatedUserService.requireMatchingUserId(jwt, userId);
    ResponseDTO<PostDTO> updatedPost =
        postService.updatePost(authenticatedUserId, postId, post, image);
    return ResponseEntity.status(HttpStatus.OK).body(updatedPost);
  }

  @GetMapping("/get/{postId}")
  public ResponseEntity<ResponseDTO<PostDTO>> getPost(@PathVariable Long postId) {
    ResponseDTO<PostDTO> post = postService.getPost(postId);
    return ResponseEntity.status(HttpStatus.OK).body(post);
  }

  @GetMapping("/get")
  public ResponseEntity<List<FeedPostSummaryDTO>> getPosts(
      @AuthenticationPrincipal Jwt jwt,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size) {
    Long viewerId = authenticatedUserService.getUserIdOrNull(jwt);
    List<FeedPostSummaryDTO> posts = postService.getPosts(viewerId, page, size);
    return ResponseEntity.status(HttpStatus.OK).body(posts);
  }

  @GetMapping("/search")
  public ResponseEntity<List<FeedPostSummaryDTO>> searchPosts(
      @AuthenticationPrincipal Jwt jwt,
      @RequestParam String query,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size) {
    Long viewerId = authenticatedUserService.getUserIdOrNull(jwt);
    List<FeedPostSummaryDTO> posts = postService.searchPosts(viewerId, query, page, size);
    return ResponseEntity.status(HttpStatus.OK).body(posts);
  }

  @GetMapping("/get/user/{userId}")
  public ResponseEntity<List<FeedPostSummaryDTO>> getPostsByUser(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable Long userId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size) {
    Long viewerId = authenticatedUserService.getUserIdOrNull(jwt);
    List<FeedPostSummaryDTO> posts = postService.getPostsByUser(viewerId, userId, page, size);
    return ResponseEntity.status(HttpStatus.OK).body(posts);
  }

  /**
   * @deprecated Use {@code DELETE /api/posts/delete/{postId}}; the caller's id now comes from the
   *     token.
   */
  @Deprecated
  @DeleteMapping("/delete/{userId}/{postId}")
  public ResponseEntity<ResponseDTO<PostDTO>> deletePost(
      @AuthenticationPrincipal Jwt jwt, @PathVariable Long userId, @PathVariable Long postId) {
    Long authenticatedUserId = authenticatedUserService.requireMatchingUserId(jwt, userId);
    ResponseDTO<PostDTO> post = postService.deletePost(authenticatedUserId, postId);
    return ResponseEntity.status(HttpStatus.OK).body(post);
  }

  /**
   * @deprecated Use {@code POST /api/posts/repost/{postId}}; the caller's id now comes from the
   *     token.
   */
  @Deprecated
  @PostMapping("/repost/{userId}/{postId}")
  public ResponseEntity<ResponseDTO<RepostDTO>> toggleRepost(
      @AuthenticationPrincipal Jwt jwt, @PathVariable Long userId, @PathVariable Long postId) {
    Long authenticatedUserId = authenticatedUserService.requireMatchingUserId(jwt, userId);
    ResponseDTO<RepostDTO> repost = repostService.toggleRepost(authenticatedUserId, postId);
    return ResponseEntity.status(HttpStatus.OK).body(repost);
  }

  @PreAuthorize("isAuthenticated()")
  @PostMapping(value = "/create", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<ResponseDTO<PostDTO>> createMyPost(
      @CurrentUserId Long userId,
      @RequestPart("post") @Valid PostRequestDTO post,
      @RequestPart(value = "image", required = false) MultipartFile image) {
    return ResponseEntity.ok(postService.createPost(userId, post, image));
  }

  @PreAuthorize("isAuthenticated()")
  @PutMapping("/update/{postId}")
  public ResponseEntity<ResponseDTO<PostDTO>> updateMyPost(
      @CurrentUserId Long userId,
      @PathVariable Long postId,
      @RequestPart("post") @Valid PostRequestDTO post,
      @RequestPart(value = "image", required = false) MultipartFile image) {
    return ResponseEntity.ok(postService.updatePost(userId, postId, post, image));
  }

  @PreAuthorize("isAuthenticated()")
  @DeleteMapping("/delete/{postId}")
  public ResponseEntity<ResponseDTO<PostDTO>> deleteMyPost(
      @CurrentUserId Long userId, @PathVariable Long postId) {
    return ResponseEntity.ok(postService.deletePost(userId, postId));
  }

  @PreAuthorize("isAuthenticated()")
  @PostMapping("/repost/{postId}")
  public ResponseEntity<ResponseDTO<RepostDTO>> toggleMyRepost(
      @CurrentUserId Long userId, @PathVariable Long postId) {
    return ResponseEntity.ok(repostService.toggleRepost(userId, postId));
  }
}
