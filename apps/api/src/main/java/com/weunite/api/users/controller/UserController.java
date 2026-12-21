package com.weunite.api.users.controller;

import com.weunite.api.common.response.ResponseDTO;
import com.weunite.api.common.security.service.AuthenticatedUserService;
import com.weunite.api.common.security.web.CurrentUserId;
import com.weunite.api.users.dto.UpdateUserRequestDTO;
import com.weunite.api.users.dto.UserDTO;
import com.weunite.api.users.service.UserService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/user")
@Validated
public class UserController {

  private final UserService userService;
  private final AuthenticatedUserService authenticatedUserService;

  public UserController(
      UserService userService, AuthenticatedUserService authenticatedUserService) {
    this.userService = userService;
    this.authenticatedUserService = authenticatedUserService;
  }

  @GetMapping("/username/{username}")
  public ResponseEntity<ResponseDTO<UserDTO>> getUser(@PathVariable String username) {
    ResponseDTO<UserDTO> userDTO = userService.getUser(username);
    return ResponseEntity.ok(userDTO);
  }

  @GetMapping("/id/{id}")
  public ResponseEntity<ResponseDTO<UserDTO>> getUserById(@PathVariable Long id) {
    ResponseDTO<UserDTO> userDTO = userService.getUser(id);
    return ResponseEntity.ok(userDTO);
  }

  /**
   * @deprecated Use {@code DELETE /api/user/me}; the caller's id now comes from the token.
   */
  @Deprecated
  @DeleteMapping("/delete/{username}")
  public ResponseEntity<ResponseDTO<UserDTO>> deleteUser(
      @AuthenticationPrincipal Jwt jwt, @PathVariable String username) {
    String authenticatedUsername = authenticatedUserService.requireMatchingUsername(jwt, username);
    ResponseDTO<UserDTO> userDTO = userService.deleteUser(authenticatedUsername);
    return ResponseEntity.ok(userDTO);
  }

  /**
   * @deprecated Use {@code DELETE /api/user/me/banner}; the caller's id now comes from the token.
   */
  @Deprecated
  @DeleteMapping("/banner/delete/{username}")
  public ResponseEntity<ResponseDTO<UserDTO>> deleteBanner(
      @AuthenticationPrincipal Jwt jwt, @PathVariable String username) {
    String authenticatedUsername = authenticatedUserService.requireMatchingUsername(jwt, username);
    ResponseDTO<UserDTO> userDTO = userService.deleteBanner(authenticatedUsername);
    return ResponseEntity.ok(userDTO);
  }

  /**
   * @deprecated Use {@code PUT /api/user/me}; the caller's id now comes from the token.
   */
  @Deprecated
  @PutMapping("/update/{username}")
  public ResponseEntity<ResponseDTO<UserDTO>> updateUser(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable String username,
      @RequestPart(value = "user") @Valid UpdateUserRequestDTO requestDTO,
      @RequestPart(value = "profileImage", required = false) MultipartFile profileImage,
      @RequestPart(value = "bannerImage", required = false) MultipartFile bannerImage) {
    String authenticatedUsername = authenticatedUserService.requireMatchingUsername(jwt, username);
    ResponseDTO<UserDTO> userDTO =
        userService.updateUser(requestDTO, authenticatedUsername, profileImage, bannerImage);
    return ResponseEntity.ok(userDTO);
  }

  @GetMapping("/search")
  public ResponseEntity<ResponseDTO<List<UserDTO>>> searchUsers(@RequestParam String query) {
    ResponseDTO<List<UserDTO>> response = userService.searchUsers(query);
    return ResponseEntity.ok(response);
  }

  @PreAuthorize("isAuthenticated()")
  @GetMapping("/me")
  public ResponseEntity<ResponseDTO<UserDTO>> getMe(@CurrentUserId Long userId) {
    return ResponseEntity.ok(userService.getUser(userId));
  }

  @PreAuthorize("isAuthenticated()")
  @PutMapping("/me")
  public ResponseEntity<ResponseDTO<UserDTO>> updateMe(
      @CurrentUserId Long userId,
      @RequestPart(value = "user") @Valid UpdateUserRequestDTO requestDTO,
      @RequestPart(value = "profileImage", required = false) MultipartFile profileImage,
      @RequestPart(value = "bannerImage", required = false) MultipartFile bannerImage) {
    String username = authenticatedUserService.requireUsername(userId);
    return ResponseEntity.ok(
        userService.updateUser(requestDTO, username, profileImage, bannerImage));
  }

  @PreAuthorize("isAuthenticated()")
  @DeleteMapping("/me")
  public ResponseEntity<ResponseDTO<UserDTO>> deleteMe(@CurrentUserId Long userId) {
    String username = authenticatedUserService.requireUsername(userId);
    return ResponseEntity.ok(userService.deleteUser(username));
  }

  @PreAuthorize("isAuthenticated()")
  @DeleteMapping("/me/banner")
  public ResponseEntity<ResponseDTO<UserDTO>> deleteMyBanner(@CurrentUserId Long userId) {
    String username = authenticatedUserService.requireUsername(userId);
    return ResponseEntity.ok(userService.deleteBanner(username));
  }
}
