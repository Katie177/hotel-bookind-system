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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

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
    void testCreateBookingSuccess() {
        when(bookingRepository.save(any(Booking.class))).thenReturn(testBooking);
        when(hotelServiceClient.confirmAvailability(anyLong(), anyString(), any(LocalDate.class), anyString()))
                .thenReturn(true);
        when(bookingMapper.toDto(any(Booking.class))).thenReturn(testBookingDto);

        BookingDto result = bookingService.createBooking(bookingRequest, 1L, "token");

        assertNotNull(result);
        assertEquals("CONFIRMED", result.getStatus());
        verify(bookingRepository, times(2)).save(any(Booking.class));
    }

    @Test
    void testCreateBookingRoomNotAvailable() {
        when(bookingRepository.save(any(Booking.class))).thenReturn(testBooking);
        when(hotelServiceClient.confirmAvailability(anyLong(), anyString(), any(LocalDate.class), anyString()))
                .thenReturn(false);

        assertThrows(RuntimeException.class, () -> {
            bookingService.createBooking(bookingRequest, 1L, "token");
        });
    }

    @Test
    void testGetUserBookings() {
        when(bookingRepository.findByUserId(1L)).thenReturn(java.util.List.of(testBooking));
        when(bookingMapper.toDto(testBooking)).thenReturn(testBookingDto);

        var result = bookingService.getUserBookings(1L);

        assertNotNull(result);
        assertEquals(1, result.size());
    }

    @Test
    void testCancelBooking() {
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(testBooking));

        bookingService.cancelBooking(1L, "token");

        verify(bookingRepository).save(any(Booking.class));
        verify(hotelServiceClient).releaseRoom(anyLong(), anyString(), anyString());
    }

}
