package com.outfito.backend.config;

import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class ProductImageWebConfig implements WebMvcConfigurer {
  private final Path directory;

  public ProductImageWebConfig(
      @Value("${app.upload.directory:uploads/products}") String directory) {
    this.directory = Path.of(directory).toAbsolutePath().normalize();
  }

  @Override
  public void addResourceHandlers(ResourceHandlerRegistry registry) {
    String location = directory.toUri().toString();
    if (!location.endsWith("/")) location += "/";
    registry.addResourceHandler("/uploads/products/**").addResourceLocations(location);
  }
}
