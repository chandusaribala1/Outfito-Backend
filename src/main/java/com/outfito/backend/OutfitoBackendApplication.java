package com.outfito.backend;

import com.outfito.backend.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class OutfitoBackendApplication {
  public static void main(String[] args) {
    SpringApplication.run(OutfitoBackendApplication.class, args);
  }
}
