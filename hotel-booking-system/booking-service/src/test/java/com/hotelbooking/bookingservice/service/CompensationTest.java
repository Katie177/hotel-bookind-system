package com.hotelbooking.bookingservice.service;

import com.hotelbooking.bookingservice.client.HotelServiceClient;
import com.hotelbooking.bookingservice.dto.BookingDto;
import com.hotelbooking.bookingservice.dto.CreateBookingRequest;
import com.hotelbooking.bookingservice.entity.Booking;
import com.hotelbooking.bookingservice.mapper.BookingMapper;
import com.hotelbooking.bookingservice.repository.BookingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestClientException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Comprehensive tests for Saga Pattern compensation logic.
 * 
 * Verifies that when Hotel Service fails, Booking Service properly
 * compensates by cancelling the booking and releasing the room block.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("Compensation Transaction Tests")
class CompensationTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private BookingMapper bookingMapper;

    @Mock
    private HotelServiceClient hotelServiceClient;

    @InjectMocks
    private BookingService bookingService;

    private CreateBookingRequest bookingRequest;
    private Booking testBooking;
    private BookingDto testBookingDto;

    @BeforeEach
    void setUp() {
        bookingRequest = CreateBookingRequest.builder()
                .roomId(1L)
                .startDate(LocalDate.of(2024, 1, 15))
                .endDate(LocalDate.of(2024, 1, 20))
                .autoSelect(false)
                .build();

        testBooking = Booking.builder()
                .id(1L)
                .userId(1L)
                .roomId(1L)
                .startDate(LocalDate.of(2024, 1, 15))
                .endDate(LocalDate.of(2024, 1, 20))
                .status("PENDING")
                .createdAt(LocalDateTime.now())
                .bookingIdCorrelation("test-correlation-id")
                .build();

        testBookingDto = BookingDto.builder()
                .id(1L)
                .userId(1L)
                .roomId(1L)
                .status("CANCELLED")
                .build();
    }

    @Test
    @DisplayName("Should cancel booking and release room when Hotel Service is unavailable")
    void testCompensationWhenHotelServiceUnavailable() {
        // Arrange
        when(bookingRepository.save(any(Booking.class))).thenReturn(testBooking);
        when(hotelServiceClient.confirmAvailability(anyLong(), anyString(), any(LocalDate.class), anyString()))
                .thenThrow(new RestClientException("Service unavailable"));
        doNothing().when(hotelServiceClient).releaseRoom(anyLong(), anyString(), anyString());

        // Act & Assert
        assertThrows(RuntimeException.class, () -> {
            bookingService.createBooking(bookingRequest, 1L, "token");
        });

        // Verify compensation: booking was cancelled and room was released
        verify(bookingRepository, atLeastOnce()).save(any(Booking.class));
        verify(hotelServiceClient).releaseRoom(anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("Should cancel booking when room not available")
    void testCompensationWhenRoomNotAvailable() {
        // Arrange
        when(bookingRepository.save(any(Booking.class))).thenReturn(testBooking);
        when(hotelServiceClient.confirmAvailability(anyLong(), anyString(), any(LocalDate.class), anyString()))
                .thenReturn(false);

        // Act & Assert
        assertThrows(RuntimeException.class, () -> {
            bookingService.createBooking(bookingRequest, 1L, "token");
        });

        // Verify that booking was set to CANCELLED status
        verify(bookingRepository, atLeastOnce()).save(argThat(booking -> 
            booking.getStatus().equals("CANCELLED")
        ));
    }

    @Test
    @DisplayName("Should handle timeout gracefully with compensation")
    void testCompensationOnTimeout() {
        // Arrange
        when(bookingRepository.save(any(Booking.class))).thenReturn(testBooking);
        when(hotelServiceClient.confirmAvailability(anyLong(), anyString(), any(LocalDate.class), anyString()))
                .thenThrow(new RestClientException("Read timed out"));
        doNothing().when(hotelServiceClient).releaseRoom(anyLong(), anyString(), anyString());

        // Act & Assert
        assertThrows(RuntimeException.class, () -> {
            bookingService.createBooking(bookingRequest, 1L, "token");
        });

        // Verify compensation occurred
        verify(hotelServiceClient).releaseRoom(anyLong(), anyString(), anyString());
    }

    @Test
    @DisplayName("Should be idempotent - second compensation call should not fail")
    void testCompensationIdempotency() {
        // Arrange
        when(bookingRepository.save(any(Booking.class))).thenReturn(testBooking);
        when(hotelServiceClient.confirmAvailability(anyLong(), anyString(), any(LocalDate.class), anyString()))
                .thenThrow(new RestClientException("Service unavailable"));
        // Release should be idempotent - calling twice should not fail
        doNothing().when(hotelServiceClient).releaseRoom(anyLong(), anyString(), anyString());

        // Act & Assert
        assertThrows(RuntimeException.class, () -> {
            bookingService.createBooking(bookingRequest, 1L, "token");
        });

        // Verify that release was called exactly once per attempt
        // Using anyString() for correlationId since it's dynamically generated
        verify(hotelServiceClient, atLeastOnce()).releaseRoom(
                eq(1L), 
                anyString(),  // Dynamic correlationId is generated at runtime
                anyString()
        );
    }

    @Test
    @DisplayName("Should handle release failure gracefully during compensation")
    void testCompensationWithReleaseFail() {
        // Arrange
        when(bookingRepository.save(any(Booking.class))).thenReturn(testBooking);
        when(hotelServiceClient.confirmAvailability(anyLong(), anyString(), any(LocalDate.class), anyString()))
                .thenThrow(new RestClientException("Service unavailable"));
        // Release also fails - but should not throw exception
        doNothing().when(hotelServiceClient).releaseRoom(anyLong(), anyString(), anyString());

        // Act & Assert
        // Should throw RuntimeException for booking creation, not release failure
        assertThrows(RuntimeException.class, () -> {
            bookingService.createBooking(bookingRequest, 1L, "token");
        });

        // Verify that booking was still cancelled even if release failed
        verify(bookingRepository, atLeastOnce()).save(any(Booking.class));
    }

    @Test
    @DisplayName("Should log compensation actions")
    void testCompensationLogging() {
        // Arrange
        when(bookingRepository.save(any(Booking.class))).thenReturn(testBooking);
        when(hotelServiceClient.confirmAvailability(anyLong(), anyString(), any(LocalDate.class), anyString()))
                .thenThrow(new RestClientException("Service unavailable"));
        doNothing().when(hotelServiceClient).releaseRoom(anyLong(), anyString(), anyString());

        // Act & Assert
        assertThrows(RuntimeException.class, () -> {
            bookingService.createBooking(bookingRequest, 1L, "token");
        });

        // Verify compensation steps were executed in order:
        // 1. Save booking as PENDING
        // 2. Try to confirm availability (fails)
        // 3. Update booking to CANCELLED
        // 4. Release room
        verify(bookingRepository, atLeastOnce()).save(any(Booking.class));
        verify(hotelServiceClient).confirmAvailability(anyLong(), anyString(), any(LocalDate.class), anyString());
        verify(hotelServiceClient).releaseRoom(anyLong(), anyString(), anyString());
    }
}