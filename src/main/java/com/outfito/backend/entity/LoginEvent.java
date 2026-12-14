package com.outfito.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "login_events")
public class LoginEvent {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "user_id", nullable = false)
  private User user;

  @Column(name = "logged_in_at", nullable = false)
  private Instant loggedInAt = Instant.now();

  protected LoginEvent() {}

  public LoginEvent(User user) {
    this.user = user;
  }
}
