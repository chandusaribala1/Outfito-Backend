package com.outfito.backend.client;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.outfito.backend.config.AppProperties;
import com.outfito.backend.dto.PincodeResponse;
import java.util.Arrays;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class PincodeClient {
  private static final Logger log = LoggerFactory.getLogger(PincodeClient.class);
  private final RestTemplate restTemplate;
  private final AppProperties properties;

  public PincodeClient(RestTemplate restTemplate, AppProperties properties) {
    this.restTemplate = restTemplate;
    this.properties = properties;
  }

  // LEARNING NOTE: RestTemplate keeps this simple synchronous lookup separate from order
  // processing.
  public Optional<PincodeResponse> lookup(String pin) {
    try {
      IndiaPostResponse[] rows =
          restTemplate.getForObject(
              properties.pincode().baseUrl() + "/pincode/{pin}", IndiaPostResponse[].class, pin);
      return Optional.ofNullable(rows)
          .flatMap(values -> Arrays.stream(values).findFirst())
          .filter(row -> "Success".equalsIgnoreCase(row.status()))
          .flatMap(row -> Optional.ofNullable(row.postOffice()))
          .flatMap(offices -> offices.stream().findFirst())
          // Optional.map turns the external API's first PostOffice into our small response record.
          .map(post -> new PincodeResponse(pin, post.district(), post.state()));
    } catch (Exception ex) {
      log.warn("Pincode lookup failed for postal code {}", pin);
      return Optional.empty();
    }
  }

  public record IndiaPostResponse(
      @JsonProperty("Message") String message,
      @JsonProperty("Status") String status,
      @JsonProperty("PostOffice") java.util.List<PostOffice> postOffice) {}

  public record PostOffice(
      @JsonProperty("District") String district, @JsonProperty("State") String state) {}
}
