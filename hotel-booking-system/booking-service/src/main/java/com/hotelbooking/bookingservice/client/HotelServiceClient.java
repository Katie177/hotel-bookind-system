package com.hotelbooking.bookingservice.client;

import com.hotelbooking.bookingservice.dto.RoomDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import java.time.LocalDate;

/**
 * HTTP Client for Hotel Service.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HotelServiceClient {

    private final RestTemplate restTemplate;

    @Value("${hotel.service.url:http://hotel-service:8081}")
    private String hotelServiceUrl;

    @Retryable(
            retryFor = RestClientException.class,
            maxAttempts = 3,
            backoff = @Backoff(delay = 1000, multiplier = 2)
    )
    @CircuitBreaker(name = "hotelService")
    public boolean confirmAvailability(Long roomId, String requestId, LocalDate endDate, String token) {
        try {
            String url = hotelServiceUrl + "/api/rooms/" + roomId + "/confirm-availability" +
                    "?requestId=" + requestId + "&endDate=" + endDate;

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            if (token != null) {
                headers.setBearerAuth(token);
            }
            HttpEntity<String> entity = new HttpEntity<>(headers);

            Boolean response = restTemplate.postForObject(url, entity, Boolean.class);
            return response != null && response;
        } catch (RestClientException e) {
            log.warn("Failed to confirm availability for room {}", roomId);
            throw e;
        }
    }

    @Retryable(
            retryFor = RestClientException.class,
            maxAttempts = 3,
            backoff = @Backoff(delay = 1000, multiplier = 2)
    )
    @CircuitBreaker(name = "hotelService")
    public void releaseRoom(Long roomId, String requestId, String token) {
        try {
            String url = hotelServiceUrl + "/api/rooms/" + roomId + "/release" +
                    "?requestId=" + requestId;

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            if (token != null) {
                headers.setBearerAuth(token);
            }
            HttpEntity<String> entity = new HttpEntity<>(headers);

            restTemplate.postForObject(url, entity, Void.class);
        } catch (RestClientException e) {
            log.warn("Failed to release room {}", roomId);
            throw e;
        }
    }

    @Retryable(
            retryFor = RestClientException.class,
            maxAttempts = 3,
            backoff = @Backoff(delay = 1000, multiplier = 2)
    )
    @CircuitBreaker(name = "hotelService")
    public Long getBestAvailableRoomId(String token) {
        try {
            String url = hotelServiceUrl + "/api/rooms/best-available";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            if (token != null) {
                headers.setBearerAuth(token);
            }
            HttpEntity<String> entity = new HttpEntity<>(headers);

            RoomDto response = restTemplate.getForObject(url, RoomDto.class);
            return response != null ? response.getId() : null;
        } catch (RestClientException e) {
            log.warn("Failed to get best available room");
            throw e;
        }
    }

    @Retryable(
            retryFor = RestClientException.class,
            maxAttempts = 3,
            backoff = @Backoff(delay = 1000, multiplier = 2)
    )
    @CircuitBreaker(name = "hotelService")
    public void incrementBookingCount(Long roomId, String token) {
        try {
            String url = hotelServiceUrl + "/api/rooms/" + roomId + "/increment-booked";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            if (token != null) {
                headers.setBearerAuth(token);
            }
            HttpEntity<String> entity = new HttpEntity<>(headers);

            restTemplate.postForObject(url, entity, Void.class);
        } catch (RestClientException e) {
            log.warn("Failed to increment booking count for room {}", roomId);
            throw e;
        }
    }

    @Retryable(
            retryFor = RestClientException.class,
            maxAttempts = 3,
            backoff = @Backoff(delay = 1000, multiplier = 2)
    )
    @CircuitBreaker(name = "hotelService")
    public void decrementBookingCount(Long roomId, String token) {
        try {
            String url = hotelServiceUrl + "/api/rooms/" + roomId + "/decrement-booked";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            if (token != null) {
                headers.setBearerAuth(token);
            }
            HttpEntity<String> entity = new HttpEntity<>(headers);

            restTemplate.postForObject(url, entity, Void.class);
        } catch (RestClientException e) {
            log.warn("Failed to decrement booking count for room {}", roomId);
            throw e;
        }
    }
}
