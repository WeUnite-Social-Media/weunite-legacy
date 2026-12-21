package com.weunite.api.common.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class WebSocketOriginTest {

  @Autowired private MockMvc mockMvc;

  @Test
  @DisplayName("Should accept the SockJS handshake from a configured web origin")
  void allowsConfiguredOrigin() throws Exception {
    mockMvc
        .perform(get("/ws/info").header("Origin", "http://localhost:5173"))
        .andExpect(status().isOk());
  }

  @Test
  @DisplayName("Should reject the SockJS handshake from an unknown origin")
  void rejectsUnknownOrigin() throws Exception {
    mockMvc
        .perform(get("/ws/info").header("Origin", "https://evil.example"))
        .andExpect(status().isForbidden());
  }

  @Test
  @DisplayName("Should accept native clients that send no Origin header")
  void allowsMissingOrigin() throws Exception {
    mockMvc.perform(get("/ws/info")).andExpect(status().isOk());
  }

  @Test
  @DisplayName("Should no longer serve files from a local uploads folder")
  void doesNotServeLocalUploads() throws Exception {
    mockMvc.perform(get("/uploads/chat/file.png")).andExpect(status().isUnauthorized());
  }
}
