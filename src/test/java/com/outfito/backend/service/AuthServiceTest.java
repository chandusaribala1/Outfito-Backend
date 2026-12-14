package com.outfito.backend.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.outfito.backend.dto.LoginRequest;
import com.outfito.backend.dto.RegisterRequest;
import com.outfito.backend.dto.UserResponse;
import com.outfito.backend.entity.User;
import com.outfito.backend.exception.DuplicateEmailException;
import com.outfito.backend.repository.LoginEventRepository;
import com.outfito.backend.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
  @Mock UserRepository users;
  @Mock LoginEventRepository loginEvents;
  @Mock AuthenticationManager authenticationManager;
  private BCryptPasswordEncoder encoder;
  private AuthService service;

  @BeforeEach
  void setUp() {
    encoder = new BCryptPasswordEncoder();
    service = new AuthService(users, encoder, authenticationManager, loginEvents);
  }

  @Test
  @DisplayName("register_newEmail_savesHashedPasswordAndReturnsBasicUserDetails")
  void register_newEmail_savesHashedPasswordAndReturnsBasicUserDetails() {
    when(users.findByEmail("shopper@example.com")).thenReturn(Optional.empty());
    when(users.save(any())).thenAnswer(call -> call.getArgument(0));
    when(authenticationManager.authenticate(any()))
        .thenReturn(
            new UsernamePasswordAuthenticationToken(
                "shopper@example.com", null, java.util.List.of()));
    ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);

    UserResponse result =
        service.register(
            new RegisterRequest("Shopper", "Shopper@Example.com", "9876543210", "password123"),
            new MockHttpServletRequest(),
            new MockHttpServletResponse());

    verify(users).save(captor.capture());
    assertThat(captor.getValue().getPasswordHash()).isNotEqualTo("password123");
    assertThat(encoder.matches("password123", captor.getValue().getPasswordHash())).isTrue();
    assertThat(captor.getValue().getEmail()).isEqualTo("shopper@example.com");
    assertThat(result.email()).isEqualTo("shopper@example.com");
  }

  @Test
  @DisplayName("register_duplicateEmail_throwsConflict")
  void register_duplicateEmail_throwsConflict() {
    when(users.findByEmail("shopper@example.com"))
        .thenReturn(
            Optional.of(
                new User(
                    "Shopper", "shopper@example.com", "9876543210", "hash", User.Role.CUSTOMER)));
    assertThatThrownBy(
            () ->
                service.register(
                    new RegisterRequest(
                        "Shopper", "Shopper@example.com", "9876543210", "password123"),
                    new MockHttpServletRequest(),
                    new MockHttpServletResponse()))
        .isInstanceOf(DuplicateEmailException.class);
  }

  @Test
  @DisplayName("login_wrongPassword_throwsBadCredentials")
  void login_wrongPassword_throwsBadCredentials() {
    when(authenticationManager.authenticate(any()))
        .thenThrow(new BadCredentialsException("bad credentials"));
    assertThatThrownBy(
            () ->
                service.login(
                    new LoginRequest("shopper@example.com", "wrong-pass"),
                    new MockHttpServletRequest(),
                    new MockHttpServletResponse()))
        .isInstanceOf(BadCredentialsException.class);
  }

  @Test
  @DisplayName("login_emailWithUppercase_looksUpLowercaseEmail")
  void login_emailWithUppercase_looksUpLowercaseEmail() {
    User user =
        new User(
            "Shopper",
            "shopper@example.com",
            "9876543210",
            encoder.encode("password123"),
            User.Role.CUSTOMER);
    when(authenticationManager.authenticate(any()))
        .thenReturn(
            new UsernamePasswordAuthenticationToken(
                "shopper@example.com", null, java.util.List.of()));
    when(users.findByEmail("shopper@example.com")).thenReturn(Optional.of(user));

    UserResponse result =
        service.login(
            new LoginRequest("Shopper@Example.com", "password123"),
            new MockHttpServletRequest(),
            new MockHttpServletResponse());

    assertThat(result.email()).isEqualTo("shopper@example.com");
    verify(users).findByEmail("shopper@example.com");
    verify(authenticationManager).authenticate(any(Authentication.class));
  }
}
