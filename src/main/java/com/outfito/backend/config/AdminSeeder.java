package com.outfito.backend.config;

import com.outfito.backend.entity.User;
import com.outfito.backend.repository.UserRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminSeeder implements ApplicationRunner {
  private final AppProperties properties;
  private final UserRepository users;
  private final PasswordEncoder encoder;

  public AdminSeeder(AppProperties properties, UserRepository users, PasswordEncoder encoder) {
    this.properties = properties;
    this.users = users;
    this.encoder = encoder;
  }

  @Override
  public void run(ApplicationArguments args) {
    var admin = properties.admin();
    if (admin.email() != null
        && !admin.email().isBlank()
        && admin.password() != null
        && !admin.password().isBlank()) {
      String email = admin.email().trim().toLowerCase();
      if (users.findByEmail(email).isEmpty())
        users.save(
            new User(
                "Outfito Admin",
                email,
                "0000000000",
                encoder.encode(admin.password()),
                User.Role.ADMIN));
    }
  }
}
