package com.weunite.api.chat.dto;

import jakarta.validation.constraints.NotEmpty;
import java.util.Set;

/**
 * @param initiatorUserId deprecated and optional: the server takes the initiator from the token. If
 *     sent, it must match the token.
 */
public record CreateConversationRequestDTO(
    Long initiatorUserId,
    @NotEmpty(message = "At least one participant is required") Set<Long> participantIds) {}
