package com.outfito.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.outfito.backend.dto.UserResponse;
import com.outfito.backend.service.AuthService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {
  @Autowired MockMvc mvc;
  @MockitoBean AuthService auth;

  @Test
  @DisplayName("register_validBody_returns201AndBasicUserDetails")
  void register_validBody_returns201AndBasicUserDetails() throws Exception {
    when(auth.register(any(), any(), any()))
        .thenReturn(new UserResponse(1L, "Shopper", "shopper@example.com", "9876543210"));
    mvc.perform(
            post("/api/auth/register")
                .contentType("application/json")
                .content(
"""
{"fullName":"Shopper","email":"shopper@example.com","mobile":"9876543210","password":"password123"}
"""))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(1))
        .andExpect(jsonPath("$.email").value("shopper@example.com"))
        .andExpect(jsonPath("$.password").doesNotExist())
        .andExpect(jsonPath("$.token").doesNotExist());
  }

  @Test
  @DisplayName("login_validCredentials_returnsBasicUserDetailsWithoutTokenOrPassword")
  void login_validCredentials_returnsBasicUserDetailsWithoutTokenOrPassword() throws Exception {
    when(auth.login(any(), any(), any()))
        .thenReturn(new UserResponse(1L, "Shopper", "shopper@example.com", "9876543210"));
    mvc.perform(
            post("/api/auth/login")
                .contentType("application/json")
                .content(
                    """
                    {"email":"shopper@example.com","password":"password123"}
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.fullName").value("Shopper"))
        .andExpect(jsonPath("$.email").value("shopper@example.com"))
        .andExpect(jsonPath("$.password").doesNotExist())
        .andExpect(jsonPath("$.token").doesNotExist());
  }

  @Test
  @DisplayName("register_invalidBody_returnsFieldErrors")
  void register_invalidBody_returnsFieldErrors() throws Exception {
    mvc.perform(
            post("/api/auth/register")
                .contentType("application/json")
                .content(
                    """
                    {"fullName":"S","email":"bad","mobile":"123","password":"short"}
                    """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors.email").exists())
        .andExpect(jsonPath("$.timestamp").exists())
        .andExpect(jsonPath("$.path").value("/api/auth/register"));
  }

  @Test
  @DisplayName("login_wrongCredentials_returns401")
  void login_wrongCredentials_returns401() throws Exception {
    when(auth.login(any(), any(), any())).thenThrow(new BadCredentialsException("bad"));
    mvc.perform(
            post("/api/auth/login")
                .contentType("application/json")
                .content(
                    """
                    {"email":"shopper@example.com","password":"password123"}
                    """))
        .andExpect(status().isUnauthorized())
        .andExpect(
            jsonPath("$.message")
                .value(
                    "We could not find an account with those details. Check your email and"
                        + " password."));
  }
}
