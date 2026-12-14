package com.outfito.backend.controller;

import com.outfito.backend.dto.LoginRequest;
import com.outfito.backend.dto.RegisterRequest;
import com.outfito.backend.dto.UserResponse;
import com.outfito.backend.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
  private final AuthService auth;

  public AuthController(AuthService auth) {
    this.auth = auth;
  }

  @PostMapping("/register")
  public ResponseEntity<UserResponse> register(
      @Valid @RequestBody RegisterRequest request,
      HttpServletRequest servletRequest,
      HttpServletResponse response) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(auth.register(request, servletRequest, response));
  }

  @PostMapping("/login")
  public ResponseEntity<UserResponse> login(
      @Valid @RequestBody LoginRequest request,
      HttpServletRequest servletRequest,
      HttpServletResponse response) {
    return ResponseEntity.ok(auth.login(request, servletRequest, response));
  }

  @GetMapping("/me")
  public ResponseEntity<UserResponse> me(Authentication authentication) {
    return ResponseEntity.ok(auth.me(authentication.getName()));
  }

  @PostMapping("/logout")
  public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
    auth.logout(request, response);
    return ResponseEntity.noContent().build();
  }
}
