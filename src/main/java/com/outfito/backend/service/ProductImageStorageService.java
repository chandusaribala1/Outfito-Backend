package com.outfito.backend.service;

import com.outfito.backend.exception.BadRequestException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ProductImageStorageService {
  private static final long MAX_IMAGE_SIZE = 5 * 1024 * 1024;
  private static final Map<String, String> EXTENSIONS =
      Map.of("image/jpeg", ".jpg", "image/png", ".png", "image/webp", ".webp", "image/gif", ".gif");

  private final Path directory;
  private final String publicBaseUrl;

  public ProductImageStorageService(
      @Value("${app.upload.directory:uploads/products}") String directory,
      @Value("${app.upload.public-base-url:http://localhost:8080}") String publicBaseUrl) {
    this.directory = Path.of(directory).toAbsolutePath().normalize();
    this.publicBaseUrl = publicBaseUrl.replaceAll("/+$", "");
  }

  public String store(MultipartFile image) {
    if (image == null || image.isEmpty()) throw new BadRequestException("Choose a product image.");
    if (image.getSize() > MAX_IMAGE_SIZE)
      throw new BadRequestException("Product images must be 5 MB or smaller.");
    String extension = EXTENSIONS.get(image.getContentType());
    if (extension == null) throw new BadRequestException("Upload a JPEG, PNG, WEBP, or GIF image.");

    String fileName = UUID.randomUUID() + extension;
    Path destination = directory.resolve(fileName).normalize();
    if (!destination.startsWith(directory))
      throw new BadRequestException("Invalid image file name.");
    try {
      Files.createDirectories(directory);
      Files.copy(image.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);
    } catch (IOException ex) {
      throw new IllegalStateException("Could not store the product image.", ex);
    }
    return publicBaseUrl + "/uploads/products/" + fileName;
  }
}
