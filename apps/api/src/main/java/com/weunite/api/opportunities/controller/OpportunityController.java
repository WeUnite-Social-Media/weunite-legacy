package com.weunite.api.opportunities.controller;

import com.weunite.api.common.response.ResponseDTO;
import com.weunite.api.common.security.service.AuthenticatedUserService;
import com.weunite.api.common.security.web.CurrentUserId;
import com.weunite.api.opportunities.dto.OpportunityDTO;
import com.weunite.api.opportunities.dto.OpportunityRequestDTO;
import com.weunite.api.opportunities.service.OpportunityService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/opportunities")
@Validated
public class OpportunityController {

  private final OpportunityService opportunityService;
  private final AuthenticatedUserService authenticatedUserService;

  public OpportunityController(
      OpportunityService opportunityService, AuthenticatedUserService authenticatedUserService) {
    this.opportunityService = opportunityService;
    this.authenticatedUserService = authenticatedUserService;
  }

  /**
   * @deprecated Use {@code POST /api/opportunities/create}; the caller's id now comes from the
   *     token.
   */
  @Deprecated
  @PostMapping(value = "/create/{companyId}")
  public ResponseEntity<ResponseDTO<OpportunityDTO>> createOpportunity(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable Long companyId,
      @RequestPart("opportunity") @Valid OpportunityRequestDTO opportunity) {
    Long authenticatedUserId = authenticatedUserService.requireMatchingUserId(jwt, companyId);
    ResponseDTO<OpportunityDTO> createdOpportunity =
        opportunityService.createOpportunity(authenticatedUserId, opportunity);
    return ResponseEntity.status(HttpStatus.OK).body(createdOpportunity);
  }

  /**
   * @deprecated Use {@code PUT /api/opportunities/update/{opportunityId}}; the caller's id now
   *     comes from the token.
   */
  @Deprecated
  @PutMapping("/update/{companyId}/{opportunityId}")
  public ResponseEntity<ResponseDTO<OpportunityDTO>> updateOpportunity(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable Long companyId,
      @PathVariable Long opportunityId,
      @RequestBody @Valid OpportunityRequestDTO opportunity) {
    Long authenticatedUserId = authenticatedUserService.requireMatchingUserId(jwt, companyId);
    ResponseDTO<OpportunityDTO> updatedOpportunity =
        opportunityService.updateOpportunity(authenticatedUserId, opportunityId, opportunity);
    return ResponseEntity.status(HttpStatus.OK).body(updatedOpportunity);
  }

  @GetMapping("/get/{opportunityId}")
  public ResponseEntity<ResponseDTO<OpportunityDTO>> getOpportunity(
      @PathVariable Long opportunityId) {
    ResponseDTO<OpportunityDTO> opportunity = opportunityService.getOpportunity(opportunityId);
    return ResponseEntity.status(HttpStatus.OK).body(opportunity);
  }

  @GetMapping("/get")
  public ResponseEntity<List<OpportunityDTO>> getOpportunities(
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
    List<OpportunityDTO> opportunities = opportunityService.getOpportunities(page, size);
    return ResponseEntity.status(HttpStatus.OK).body(opportunities);
  }

  @GetMapping("/get/company/{companyId}")
  public ResponseEntity<List<OpportunityDTO>> getOpportunitiesByCompanyId(
      @PathVariable Long companyId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size) {
    List<OpportunityDTO> opportunities =
        opportunityService.getOpportunitiesByCompanyId(companyId, page, size);
    return ResponseEntity.status(HttpStatus.OK).body(opportunities);
  }

  /**
   * @deprecated Use {@code DELETE /api/opportunities/delete/{opportunityId}}; the caller's id now
   *     comes from the token.
   */
  @Deprecated
  @DeleteMapping("/delete/{companyId}/{opportunityId}")
  public ResponseEntity<ResponseDTO<OpportunityDTO>> deleteOpportunity(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable Long companyId,
      @PathVariable Long opportunityId) {
    Long authenticatedUserId = authenticatedUserService.requireMatchingUserId(jwt, companyId);
    ResponseDTO<OpportunityDTO> opportunity =
        opportunityService.deleteOpportunity(authenticatedUserId, opportunityId);
    return ResponseEntity.status(HttpStatus.OK).body(opportunity);
  }

  @PreAuthorize("isAuthenticated()")
  @PostMapping("/create")
  public ResponseEntity<ResponseDTO<OpportunityDTO>> createMyOpportunity(
      @CurrentUserId Long companyId,
      @RequestPart("opportunity") @Valid OpportunityRequestDTO opportunity) {
    return ResponseEntity.ok(opportunityService.createOpportunity(companyId, opportunity));
  }

  @PreAuthorize("isAuthenticated()")
  @PutMapping("/update/{opportunityId}")
  public ResponseEntity<ResponseDTO<OpportunityDTO>> updateMyOpportunity(
      @CurrentUserId Long companyId,
      @PathVariable Long opportunityId,
      @RequestBody @Valid OpportunityRequestDTO opportunity) {
    return ResponseEntity.ok(
        opportunityService.updateOpportunity(companyId, opportunityId, opportunity));
  }

  @PreAuthorize("isAuthenticated()")
  @DeleteMapping("/delete/{opportunityId}")
  public ResponseEntity<ResponseDTO<OpportunityDTO>> deleteMyOpportunity(
      @CurrentUserId Long companyId, @PathVariable Long opportunityId) {
    return ResponseEntity.ok(opportunityService.deleteOpportunity(companyId, opportunityId));
  }
}
