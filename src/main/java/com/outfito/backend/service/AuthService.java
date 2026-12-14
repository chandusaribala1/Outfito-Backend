package com.outfito.backend.service;

import com.outfito.backend.dto.LoginRequest;
import com.outfito.backend.dto.RegisterRequest;
import com.outfito.backend.dto.UserResponse;
import com.outfito.backend.entity.LoginEvent;
import com.outfito.backend.entity.User;
import com.outfito.backend.exception.DuplicateEmailException;
import com.outfito.backend.repository.LoginEventRepository;
import com.outfito.backend.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {
  private static final Logger log = LoggerFactory.getLogger(AuthService.class);
  private final UserRepository users;
  private final PasswordEncoder encoder;
  private final AuthenticationManager authenticationManager;
  private final LoginEventRepository loginEvents;

  // LEARNING NOTE: Optional lookups avoid null checks; @Transactional keeps the account insert
  // atomic.
  @Transactional
  public UserResponse register(
      RegisterRequest request, HttpServletRequest servletRequest, HttpServletResponse response) {
    String email = normalize(request.email());
    if (users.findByEmail(email).isPresent()) {
      throw new DuplicateEmailException("An account with this email already exists.");
    }
    User.Role role;
    try {
      role =
          User.Role.valueOf(
              request.role() == null ? "CUSTOMER" : request.role().trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException ex) {
      throw new IllegalArgumentException("Role must be CUSTOMER or VENDOR.");
    }
    if (role == User.Role.ADMIN)
      throw new IllegalArgumentException("Admin registration is not available.");
    if (role == User.Role.VENDOR
        && (request.sellingProducts() == null || request.sellingProducts().isEmpty()))
      throw new IllegalArgumentException("Choose at least one product type to sell.");
    User newUser =
        role == User.Role.VENDOR
            ? new User(
                request.fullName().trim(),
                email,
                request.mobile(),
                encoder.encode(request.password()),
                request.sellingProducts())
            : new User(
                request.fullName().trim(),
                email,
                request.mobile(),
                encoder.encode(request.password()),
                role);
    User user = users.save(newUser);
    log.info("User registered: {}", email);
    if (role == User.Role.CUSTOMER)
      createSession(email, request.password(), servletRequest, response);
    return UserResponse.from(user);
  }

  @Transactional
  public UserResponse login(
      LoginRequest request, HttpServletRequest servletRequest, HttpServletResponse response) {
    String email = normalize(request.email());
    createSession(email, request.password(), servletRequest, response);
    User user = users.findByEmail(email).orElseThrow();
    if (user.getRole() == User.Role.CUSTOMER) loginEvents.save(new LoginEvent(user));
    return UserResponse.from(user);
  }

  @Transactional(readOnly = true)
  public UserResponse me(String email) {
    return UserResponse.from(users.findByEmail(normalize(email)).orElseThrow());
  }

  public void logout(HttpServletRequest request, HttpServletResponse response) {
    if (request.getSession(false) != null) {
      request.getSession(false).invalidate();
    }
    SecurityContextHolder.clearContext();
  }

  private void createSession(
      String email, String password, HttpServletRequest request, HttpServletResponse response) {
    Authentication authentication =
        authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(email, password));
    SecurityContext context = SecurityContextHolder.createEmptyContext();
    context.setAuthentication(authentication);
    if (request.getSession(false) != null) {
      request.changeSessionId();
    }
    SecurityContextHolder.setContext(context);
    // LEARNING NOTE: Spring Security 6 does not save a manual login to the session automatically.
    new HttpSessionSecurityContextRepository().saveContext(context, request, response);
  }

  private String normalize(String email) {
    return email.trim().toLowerCase(Locale.ROOT);
  }
}
