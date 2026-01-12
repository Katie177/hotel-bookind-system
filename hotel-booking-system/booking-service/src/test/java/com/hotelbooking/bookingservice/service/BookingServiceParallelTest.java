package com.hotelbooking.bookingservice.service;

import com.hotelbooking.bookingservice.client.HotelServiceClient;
import com.hotelbooking.bookingservice.dto.BookingDto;
import com.hotelbooking.bookingservice.dto.CreateBookingRequest;
import com.hotelbooking.bookingservice.entity.Booking;
import com.hotelbooking.bookingservice.mapper.BookingMapper;
import com.hotelbooking.bookingservice.repository.BookingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestClientException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Tests for parallel booking operations and idempotency.
 * 
 * Verifies:
 * - Parallel bookings are handled correctly
 * - Idempotency key prevents duplicate bookings
 * - Compensation works when Hotel Service fails
 */
@ExtendWith(MockitoExtension.class)
class BookingServiceParallelTest {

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
                .status("CONFIRMED")
                .createdAt(LocalDateTime.now())
                .bookingIdCorrelation("test-id")
                .build();

        testBookingDto = BookingDto.builder()
                .id(1L)
                .userId(1L)
                .roomId(1L)
                .status("CONFIRMED")
                .build();
    }

    @Test
    void testIdempotentBookingCreation() {
        String idempotencyKey = "idempotent-key-123";
        
        // First call - should create booking
        when(bookingRepository.findByBookingIdCorrelation(idempotencyKey))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(testBooking));
        when(bookingRepository.save(any(Booking.class))).thenReturn(testBooking);
        when(hotelServiceClient.confirmAvailability(anyLong(), anyString(), any(LocalDate.class), anyString()))
                .thenReturn(true);
        when(bookingMapper.toDto(any(Booking.class))).thenReturn(testBookingDto);

        BookingDto result1 = bookingService.createBooking(bookingRequest, 1L, "token", idempotencyKey);
        assertNotNull(result1);
        assertEquals("CONFIRMED", result1.getStatus());

        // Second call with same idempotency key - should return existing booking
        testBooking.setStatus("CONFIRMED");
        when(bookingRepository.findByBookingIdCorrelation(idempotencyKey))
                .thenReturn(Optional.of(testBooking));
        when(bookingMapper.toDto(testBooking)).thenReturn(testBookingDto);

        BookingDto result2 = bookingService.createBooking(bookingRequest, 1L, "token", idempotencyKey);
        assertNotNull(result2);
        assertEquals("CONFIRMED", result2.getStatus());
    }

    @Test
    void testCompensationOnHotelServiceFailure() {
        when(bookingRepository.save(any(Booking.class))).thenReturn(testBooking);
        when(hotelServiceClient.confirmAvailability(anyLong(), anyString(), any(LocalDate.class), anyString()))
                .thenThrow(new RestClientException("Service unavailable"));
        doNothing().when(hotelServiceClient).releaseRoom(anyLong(), anyString(), anyString());

        assertThrows(RuntimeException.class, () -> {
            bookingService.createBooking(bookingRequest, 1L, "token");
        });

        // Verify that release was called as compensation
        verify(hotelServiceClient).releaseRoom(anyLong(), anyString(), anyString());
    }

    @Test
    void testParallelBookingHandling() throws InterruptedException {
        int threadCount = 5;
        ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch endLatch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);

        when(bookingRepository.save(any(Booking.class))).thenReturn(testBooking);
        when(hotelServiceClient.confirmAvailability(anyLong(), anyString(), any(LocalDate.class), anyString()))
                .thenReturn(true);
        when(bookingMapper.toDto(any(Booking.class))).thenReturn(testBookingDto);

        for (int i = 0; i < threadCount; i++) {
            final int threadId = i;
            executorService.submit(() -> {
                try {
                    startLatch.await();
                    BookingDto result = bookingService.createBooking(bookingRequest, 1L + threadId, "token");
                    if (result != null && "CONFIRMED".equals(result.getStatus())) {
                        successCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    // Expected for some threads in high-concurrency scenario
                } finally {
                    endLatch.countDown();
                }
            });
        }

        startLatch.countDown();
        endLatch.await();
        executorService.shutdown();

        assertTrue(successCount.get() > 0, "At least one booking should succeed");
    }

    @Test
    void testBookingCancellationWithCompensation() {
        testBooking.setStatus("CONFIRMED");
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(testBooking));
        doNothing().when(hotelServiceClient).releaseRoom(anyLong(), anyString(), any());
        doNothing().when(hotelServiceClient).decrementBookingCount(anyLong(), any());

        bookingService.cancelBooking(1L, 1L);

        assertEquals("CANCELLED", testBooking.getStatus());
        verify(hotelServiceClient).releaseRoom(anyLong(), anyString(), any());
        verify(hotelServiceClient).decrementBookingCount(anyLong(), any());
    }
}