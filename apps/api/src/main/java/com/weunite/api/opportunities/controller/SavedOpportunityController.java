package com.weunite.api.opportunities.controller;

import com.weunite.api.common.response.ResponseDTO;
import com.weunite.api.common.security.service.AuthenticatedUserService;
import com.weunite.api.common.security.web.CurrentUserId;
import com.weunite.api.opportunities.dto.SavedOpportunityDTO;
import com.weunite.api.opportunities.service.SavedOpportunityService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/saved-opportunities")
public class SavedOpportunityController {

  private final SavedOpportunityService savedOpportunityService;
  private final AuthenticatedUserService authenticatedUserService;

  public SavedOpportunityController(
      SavedOpportunityService savedOpportunityService,
      AuthenticatedUserService authenticatedUserService) {
    this.savedOpportunityService = savedOpportunityService;
    this.authenticatedUserService = authenticatedUserService;
  }

  /**
   * @deprecated Use {@code POST /api/saved-opportunities/toggle/{opportunityId}}; the caller's id
   *     now comes from the token.
   */
  @Deprecated
  @PostMapping("/toggle/{athleteId}/{opportunityId}")
  public ResponseEntity<ResponseDTO<SavedOpportunityDTO>> toggleSavedOpportunity(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable Long athleteId,
      @PathVariable Long opportunityId) {
    Long authenticatedUserId = authenticatedUserService.requireMatchingUserId(jwt, athleteId);
    ResponseDTO<SavedOpportunityDTO> result =
        savedOpportunityService.toggleSavedOpportunity(authenticatedUserId, opportunityId);
    return ResponseEntity.status(HttpStatus.OK).body(result);
  }

  /**
   * @deprecated Use {@code GET /api/saved-opportunities/me}; the caller's id now comes from the
   *     token.
   */
  @Deprecated
  @GetMapping("/athlete/{athleteId}")
  public ResponseEntity<List<SavedOpportunityDTO>> getSavedOpportunities(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable Long athleteId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size) {
    Long authenticatedUserId = authenticatedUserService.requireMatchingUserId(jwt, athleteId);
    List<SavedOpportunityDTO> result =
        savedOpportunityService.getSavedOpportunitiesByAthlete(authenticatedUserId, page, size);
    return ResponseEntity.status(HttpStatus.OK).body(result);
  }

  /**
   * @deprecated Use {@code GET /api/saved-opportunities/isSaved/{opportunityId}}; the caller's id
   *     now comes from the token.
   */
  @Deprecated
  @GetMapping("/isSaved/{athleteId}/{opportunityId}")
  public ResponseEntity<Boolean> isSaved(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable Long athleteId,
      @PathVariable Long opportunityId) {
    Long authenticatedUserId = authenticatedUserService.requireMatchingUserId(jwt, athleteId);
    Boolean result = savedOpportunityService.isSaved(authenticatedUserId, opportunityId);
    return ResponseEntity.status(HttpStatus.OK).body(result);
  }

  @PreAuthorize("isAuthenticated()")
  @PostMapping("/toggle/{opportunityId}")
  public ResponseEntity<ResponseDTO<SavedOpportunityDTO>> toggleMySavedOpportunity(
      @CurrentUserId Long athleteId, @PathVariable Long opportunityId) {
    return ResponseEntity.ok(
        savedOpportunityService.toggleSavedOpportunity(athleteId, opportunityId));
  }

  @PreAuthorize("isAuthenticated()")
  @GetMapping("/me")
  public ResponseEntity<List<SavedOpportunityDTO>> getMySavedOpportunities(
      @CurrentUserId Long athleteId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size) {
    return ResponseEntity.ok(
        savedOpportunityService.getSavedOpportunitiesByAthlete(athleteId, page, size));
  }

  @PreAuthorize("isAuthenticated()")
  @GetMapping("/isSaved/{opportunityId}")
  public ResponseEntity<Boolean> isSavedByMe(
      @CurrentUserId Long athleteId, @PathVariable Long opportunityId) {
    return ResponseEntity.ok(savedOpportunityService.isSaved(athleteId, opportunityId));
  }
}
