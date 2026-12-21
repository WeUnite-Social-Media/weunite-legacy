package com.weunite.api.follow.controller;

import com.weunite.api.common.response.ResponseDTO;
import com.weunite.api.common.security.service.AuthenticatedUserService;
import com.weunite.api.common.security.web.CurrentUserId;
import com.weunite.api.follow.dto.FollowDTO;
import com.weunite.api.follow.dto.MutualFollowersDTO;
import com.weunite.api.follow.exception.FollowNotFoundException;
import com.weunite.api.follow.service.FollowService;
import com.weunite.api.follow.service.PrivateAccountGuard;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/follow")
public class FollowController {

  private final FollowService followService;
  private final AuthenticatedUserService authenticatedUserService;
  private final PrivateAccountGuard privateAccountGuard;

  public FollowController(
      FollowService followService,
      AuthenticatedUserService authenticatedUserService,
      PrivateAccountGuard privateAccountGuard) {
    this.privateAccountGuard = privateAccountGuard;
    this.followService = followService;
    this.authenticatedUserService = authenticatedUserService;
  }

  /**
   * @deprecated Use {@code POST /api/follow/followAndUnfollow/{followedId}}; the caller's id now
   *     comes from the token.
   */
  @Deprecated
  @PostMapping("/followAndUnfollow/{followerId}/{followedId}")
  public ResponseEntity<ResponseDTO<FollowDTO>> followAndUnfollow(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable Long followerId,
      @PathVariable Long followedId) {
    Long authenticatedFollowerId = authenticatedUserService.requireMatchingUserId(jwt, followerId);
    ResponseDTO<FollowDTO> result =
        followService.followAndUnfollow(authenticatedFollowerId, followedId);
    return ResponseEntity.status(HttpStatus.OK).body(result);
  }

  @GetMapping("/get/{followerId}/{followedId}")
  public ResponseEntity<FollowDTO> getFollow(
      @PathVariable Long followerId, @PathVariable Long followedId) {
    try {
      FollowDTO result = followService.getFollow(followerId, followedId);
      return ResponseEntity.status(HttpStatus.OK).body(result);
    } catch (FollowNotFoundException exception) {
      return ResponseEntity.status(HttpStatus.OK).body(null);
    }
  }

  @GetMapping("/followers/{userId}")
  public ResponseEntity<ResponseDTO<List<FollowDTO>>> getFollowers(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable Long userId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size) {
    privateAccountGuard.requireAccess(authenticatedUserService.getUserIdOrNull(jwt), userId);
    ResponseDTO<List<FollowDTO>> result = followService.getFollowers(userId, page, size);
    return ResponseEntity.status(HttpStatus.OK).body(result);
  }

  @GetMapping("/following/{userId}")
  public ResponseEntity<ResponseDTO<List<FollowDTO>>> getFollowing(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable Long userId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size) {
    privateAccountGuard.requireAccess(authenticatedUserService.getUserIdOrNull(jwt), userId);
    ResponseDTO<List<FollowDTO>> result = followService.getFollowing(userId, page, size);
    return ResponseEntity.status(HttpStatus.OK).body(result);
  }

  @GetMapping("/followers/{userId}/count")
  public ResponseEntity<ResponseDTO<Long>> countFollowers(@PathVariable Long userId) {
    ResponseDTO<Long> result = followService.countFollowers(userId);
    return ResponseEntity.status(HttpStatus.OK).body(result);
  }

  @GetMapping("/following/{userId}/count")
  public ResponseEntity<ResponseDTO<Long>> countFollowing(@PathVariable Long userId) {
    ResponseDTO<Long> result = followService.countFollowing(userId);
    return ResponseEntity.status(HttpStatus.OK).body(result);
  }

  @GetMapping("/mutual/{targetUserId}")
  public ResponseEntity<ResponseDTO<MutualFollowersDTO>> getMutualFollowers(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable Long targetUserId,
      @RequestParam(defaultValue = "3") int sample) {
    Long viewerId = authenticatedUserService.requireUserId(jwt);
    ResponseDTO<MutualFollowersDTO> result =
        followService.getMutualFollowers(viewerId, targetUserId, sample);
    return ResponseEntity.status(HttpStatus.OK).body(result);
  }

  /**
   * @deprecated Use {@code PUT /api/follow/accept/{followerId}}; the caller's id now comes from the
   *     token.
   */
  @Deprecated
  @PutMapping("/accept/{followerId}/{followedId}")
  public ResponseEntity<ResponseDTO<FollowDTO>> acceptFollowRequest(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable Long followerId,
      @PathVariable Long followedId) {
    Long authenticatedFollowedId = authenticatedUserService.requireMatchingUserId(jwt, followedId);
    ResponseDTO<FollowDTO> result =
        followService.acceptFollowRequest(followerId, authenticatedFollowedId);
    return ResponseEntity.status(HttpStatus.OK).body(result);
  }

  /**
   * @deprecated Use {@code PUT /api/follow/decline/{followerId}}; the caller's id now comes from
   *     the token.
   */
  @Deprecated
  @PutMapping("/decline/{followerId}/{followedId}")
  public ResponseEntity<ResponseDTO<FollowDTO>> declineFollowRequest(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable Long followerId,
      @PathVariable Long followedId) {
    Long authenticatedFollowedId = authenticatedUserService.requireMatchingUserId(jwt, followedId);
    ResponseDTO<FollowDTO> result =
        followService.declineFollowRequest(followerId, authenticatedFollowedId);
    return ResponseEntity.status(HttpStatus.OK).body(result);
  }

  @PreAuthorize("isAuthenticated()")
  @PostMapping("/followAndUnfollow/{followedId}")
  public ResponseEntity<ResponseDTO<FollowDTO>> toggleMyFollow(
      @CurrentUserId Long userId, @PathVariable Long followedId) {
    return ResponseEntity.ok(followService.followAndUnfollow(userId, followedId));
  }

  /** Accepts a pending request from {@code followerId} to follow the caller. */
  @PreAuthorize("isAuthenticated()")
  @PutMapping("/accept/{followerId}")
  public ResponseEntity<ResponseDTO<FollowDTO>> acceptMyFollowRequest(
      @CurrentUserId Long userId, @PathVariable Long followerId) {
    return ResponseEntity.ok(followService.acceptFollowRequest(followerId, userId));
  }

  /** Declines a pending request from {@code followerId} to follow the caller. */
  @PreAuthorize("isAuthenticated()")
  @PutMapping("/decline/{followerId}")
  public ResponseEntity<ResponseDTO<FollowDTO>> declineMyFollowRequest(
      @CurrentUserId Long userId, @PathVariable Long followerId) {
    return ResponseEntity.ok(followService.declineFollowRequest(followerId, userId));
  }
}
