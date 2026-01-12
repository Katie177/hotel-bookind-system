package com.hotelbooking.bookingservice.service;

import com.hotelbooking.bookingservice.client.HotelServiceClient;
import com.hotelbooking.bookingservice.dto.BookingDto;
import com.hotelbooking.bookingservice.dto.CreateBookingRequest;
import com.hotelbooking.bookingservice.entity.Booking;
import com.hotelbooking.bookingservice.mapper.BookingMapper;
import com.hotelbooking.bookingservice.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Service for managing bookings.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final BookingMapper bookingMapper;
    private final HotelServiceClient hotelServiceClient;

    @Transactional
    @Retryable(retryFor = RestClientException.class, maxAttempts = 3, backoff = @Backoff(delay = 1000, multiplier = 2))
    @CircuitBreaker(name = "hotelService")
    public BookingDto createBooking(CreateBookingRequest request, Long userId, String token) {
        String correlationId = UUID.randomUUID().toString();
        log.info("Creating booking for user {}", userId);

        Long roomId = request.getRoomId();
        if (roomId == null) {
            throw new RuntimeException("Room ID required");
        }

        Booking booking = Booking.builder()
                .userId(userId)
                .roomId(roomId)
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .status("PENDING")
                .createdAt(LocalDateTime.now())
                .bookingIdCorrelation(correlationId)
                .build();

        Booking savedBooking = bookingRepository.save(booking);

        try {
            boolean available = hotelServiceClient.confirmAvailability(
                    roomId, correlationId, request.getEndDate(), token);

            if (available) {
                savedBooking.setStatus("CONFIRMED");
                return bookingMapper.toDto(bookingRepository.save(savedBooking));
            } else {
                savedBooking.setStatus("CANCELLED");
                bookingRepository.save(savedBooking);
                throw new RuntimeException("Room not available");
            }
        } catch (RestClientException e) {
            savedBooking.setStatus("CANCELLED");
            bookingRepository.save(savedBooking);
            try {
                hotelServiceClient.releaseRoom(roomId, correlationId, token);
            } catch (Exception ex) {
                log.error("Failed to release room", ex);
            }
            throw new RuntimeException("Booking failed");
        }
    }

    @Transactional
    @Retryable(retryFor = RestClientException.class, maxAttempts = 3, backoff = @Backoff(delay = 1000, multiplier = 2))
    @CircuitBreaker(name = "hotelService")
    public BookingDto createBooking(CreateBookingRequest request, Long userId, String token, String idempotencyKey) {
        String correlationId = (idempotencyKey != null) ? idempotencyKey : UUID.randomUUID().toString();

        // Check for existing booking with the same correlation ID
        Optional<Booking> existing = bookingRepository.findByBookingIdCorrelation(correlationId);
        if (existing.isPresent()) {
            Booking existingBooking = existing.get();
            if ("CONFIRMED".equals(existingBooking.getStatus())) {
                return bookingMapper.toDto(existingBooking);
            } else {
                // If pending or cancelled, proceed or handle accordingly
            }
        }

        log.info("Creating booking (idempotent) for user {}", userId);

        Long roomId = request.getRoomId();
        if (Boolean.TRUE.equals(request.getAutoSelect())) {
            roomId = hotelServiceClient.getBestAvailableRoomId(token);
            if (roomId == null) {
                throw new RuntimeException("No available rooms");
            }
        } else if (roomId == null) {
            throw new RuntimeException("Room ID required");
        }

        Booking booking = Booking.builder()
                .userId(userId)
                .roomId(roomId)
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .status("PENDING")
                .createdAt(LocalDateTime.now())
                .bookingIdCorrelation(correlationId)
                .build();

        Booking savedBooking = bookingRepository.save(booking);
        try {
            boolean available = hotelServiceClient.confirmAvailability(
                    roomId, correlationId, request.getEndDate(), token);

            if (available) {
                savedBooking.setStatus("CONFIRMED");
                Booking confirmed = bookingRepository.save(savedBooking);
                hotelServiceClient.incrementBookingCount(roomId, token);
                return bookingMapper.toDto(confirmed);
            } else {
                savedBooking.setStatus("CANCELLED");
                bookingRepository.save(savedBooking);
                throw new RuntimeException("Room not available");
            }
        } catch (RestClientException e) {
            savedBooking.setStatus("CANCELLED");
            bookingRepository.save(savedBooking);
            try {
                hotelServiceClient.releaseRoom(roomId, correlationId, token);
            } catch (Exception ex) {
                log.error("Failed to release room", ex);
            }
            throw new RuntimeException("Booking failed");
        }
    }

    @Transactional(readOnly = true)
    public List<BookingDto> getUserBookings(Long userId) {
        return bookingRepository.findByUserId(userId).stream()
                .map(bookingMapper::toDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Page<BookingDto> getUserBookings(Long userId, Pageable pageable) {
        return bookingRepository.findByUserId(userId, pageable).map(bookingMapper::toDto);
    }

    @Transactional(readOnly = true)
    public BookingDto getBookingById(Long id) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Booking not found"));
        return bookingMapper.toDto(booking);
    }

    @Transactional(readOnly = true)
    public BookingDto getBookingById(Long id, Long userId, boolean isAdmin) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Booking not found"));
        if (!isAdmin && !booking.getUserId().equals(userId)) {
            throw new RuntimeException("Forbidden: access denied");
        }
        return bookingMapper.toDto(booking);
    }

    @Transactional
    public void cancelBooking(Long id, String token) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Booking not found"));

        if (!"CONFIRMED".equals(booking.getStatus())) {
            throw new RuntimeException("Cannot cancel booking in " + booking.getStatus() + " status");
        }

        booking.setStatus("CANCELLED");
        bookingRepository.save(booking);

        try {
            hotelServiceClient.releaseRoom(booking.getRoomId(), booking.getBookingIdCorrelation(), token);
        } catch (RestClientException e) {
            log.error("Failed to release room", e);
        }
    }

    @Transactional
    @Retryable(retryFor = RestClientException.class, maxAttempts = 3, backoff = @Backoff(delay = 1000, multiplier = 2))
    @CircuitBreaker(name = "hotelService")
    public void cancelBooking(Long id, Long userId) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Booking not found"));

        if (!booking.getUserId().equals(userId)) {
            throw new RuntimeException("Unauthorized");
        }
        if (!"CONFIRMED".equals(booking.getStatus())) {
            throw new RuntimeException("Cannot cancel booking in " + booking.getStatus() + " status");
        }

        booking.setStatus("CANCELLED");
        bookingRepository.save(booking);

        try {
            hotelServiceClient.releaseRoom(booking.getRoomId(), booking.getBookingIdCorrelation(), null);
            hotelServiceClient.decrementBookingCount(booking.getRoomId(), null);
        } catch (RestClientException e) {
            log.error("Failed to release room or decrement booking count", e);
        }
    }
}

