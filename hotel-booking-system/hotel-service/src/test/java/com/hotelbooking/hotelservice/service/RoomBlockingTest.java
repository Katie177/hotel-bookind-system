package com.hotelbooking.hotelservice.service;

import com.hotelbooking.hotelservice.entity.Hotel;
import com.hotelbooking.hotelservice.entity.Room;
import com.hotelbooking.hotelservice.mapper.RoomMapper;
import com.hotelbooking.hotelservice.repository.HotelRepository;
import com.hotelbooking.hotelservice.repository.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Tests for room blocking and reservation logic.
 * 
 * Verifies:
 * - Room blocking with request ID (idempotent)
 * - Room release
 * - Detection of blocked rooms
 * - Conflict resolution for overlapping blocks
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("Room Blocking and Reservation Tests")
class RoomBlockingTest {

    @Mock
    private RoomRepository roomRepository;

    @Mock
    private HotelRepository hotelRepository;

    @Mock
    private RoomMapper roomMapper;

    @InjectMocks
    private RoomService roomService;

    private Hotel testHotel;
    private Room testRoom;

    @BeforeEach
    void setUp() {
        testHotel = Hotel.builder().id(1L).name("Test Hotel").address("123 Test St").build();
        testRoom = Room.builder()
                .id(1L)
                .hotel(testHotel)
                .number("101")
                .available(true)
                .timesBooked(0L)
                .build();
    }

    @Test
    @DisplayName("Should block room when confirming availability")
    void testBlockRoomOnConfirmAvailability() {
        // Arrange
        String requestId = "request-123";
        LocalDate endDate = LocalDate.now().plusDays(5);
        when(roomRepository.findById(1L)).thenReturn(Optional.of(testRoom));
        when(roomRepository.save(any(Room.class))).thenReturn(testRoom);

        // Act
        boolean result = roomService.confirmAvailability(1L, requestId, endDate);

        // Assert
        assertTrue(result);
        verify(roomRepository).save(argThat(room -> 
            room.getBlockingRequestId().equals(requestId) &&
            room.getBlockedUntil().equals(endDate)
        ));
    }

    @Test
    @DisplayName("Should be idempotent - blocking with same request ID should not fail")
    void testBlockingIdempotency() {
        // Arrange
        String requestId = "request-123";
        LocalDate endDate = LocalDate.now().plusDays(5);
        testRoom.setBlockingRequestId(requestId);
        testRoom.setBlockedUntil(endDate);
        
        when(roomRepository.findById(1L)).thenReturn(Optional.of(testRoom));

        // Act
        boolean result = roomService.confirmAvailability(1L, requestId, endDate);

        // Assert
        assertTrue(result);
        // Should not call save again for same request ID
        verify(roomRepository, never()).save(any(Room.class));
    }

    @Test
    @DisplayName("Should reject blocking when room already blocked by different request")
    void testRejectBlockingWhenAlreadyBlocked() {
        // Arrange
        String currentRequestId = "request-123";
        String newRequestId = "request-456";
        LocalDate endDate = LocalDate.now().plusDays(5);
        
        testRoom.setBlockingRequestId(currentRequestId);
        testRoom.setBlockedUntil(LocalDate.now().plusDays(10));
        
        when(roomRepository.findById(1L)).thenReturn(Optional.of(testRoom));

        // Act
        boolean result = roomService.confirmAvailability(1L, newRequestId, endDate);

        // Assert
        assertFalse(result);
        verify(roomRepository, never()).save(any(Room.class));
    }

    @Test
    @DisplayName("Should release block when request ID matches")
    void testReleaseBlockWithMatchingRequestId() {
        // Arrange
        String requestId = "request-123";
        testRoom.setBlockingRequestId(requestId);
        testRoom.setBlockedUntil(LocalDate.now().plusDays(5));
        
        when(roomRepository.findById(1L)).thenReturn(Optional.of(testRoom));
        when(roomRepository.save(any(Room.class))).thenReturn(testRoom);

        // Act
        roomService.releaseRoom(1L, requestId);

        // Assert
        verify(roomRepository).save(argThat(room -> 
            room.getBlockingRequestId() == null &&
            room.getBlockedUntil() == null
        ));
    }

    @Test
    @DisplayName("Should not release block when request ID does not match")
    void testNoReleaseWithMismatchedRequestId() {
        // Arrange
        String currentRequestId = "request-123";
        String releaseRequestId = "request-456";
        testRoom.setBlockingRequestId(currentRequestId);
        testRoom.setBlockedUntil(LocalDate.now().plusDays(5));
        
        when(roomRepository.findById(1L)).thenReturn(Optional.of(testRoom));

        // Act
        roomService.releaseRoom(1L, releaseRequestId);

        // Assert
        verify(roomRepository, never()).save(any(Room.class));
        assertEquals(currentRequestId, testRoom.getBlockingRequestId());
    }

    @Test
    @DisplayName("Should allow blocking if previous block is expired")
    void testBlockingAllowedAfterExpiration() {
        // Arrange
        String oldRequestId = "request-123";
        String newRequestId = "request-456";
        LocalDate expiredDate = LocalDate.now().minusDays(1);
        LocalDate newEndDate = LocalDate.now().plusDays(5);
        
        testRoom.setBlockingRequestId(oldRequestId);
        testRoom.setBlockedUntil(expiredDate);
        
        when(roomRepository.findById(1L)).thenReturn(Optional.of(testRoom));
        when(roomRepository.save(any(Room.class))).thenReturn(testRoom);

        // Act
        boolean result = roomService.confirmAvailability(1L, newRequestId, newEndDate);

        // Assert
        assertTrue(result);
        verify(roomRepository).save(argThat(room -> 
            room.getBlockingRequestId().equals(newRequestId) &&
            room.getBlockedUntil().equals(newEndDate)
        ));
    }

    @Test
    @DisplayName("Should increment booking count")
    void testIncrementBookingCount() {
        // Arrange
        long initialCount = testRoom.getTimesBooked();
        when(roomRepository.findById(1L)).thenReturn(Optional.of(testRoom));
        when(roomRepository.save(any(Room.class))).thenReturn(testRoom);

        // Act
        roomService.incrementBookingCount(1L);

        // Assert
        verify(roomRepository).save(argThat(room -> 
            room.getTimesBooked() == initialCount + 1
        ));
    }

    @Test
    @DisplayName("Should handle blocking expiration correctly")
    void testBlockingExpiration() {
        // Arrange
        String requestId = "request-123";
        LocalDate pastDate = LocalDate.now().minusDays(1);
        LocalDate futureDate = LocalDate.now().plusDays(5);
        
        testRoom.setBlockingRequestId(requestId);
        testRoom.setBlockedUntil(pastDate);
        
        when(roomRepository.findById(1L)).thenReturn(Optional.of(testRoom));
        when(roomRepository.save(any(Room.class))).thenReturn(testRoom);

        // Act - Try to block with new request (old block is expired)
        boolean result = roomService.confirmAvailability(1L, "request-456", futureDate);

        // Assert
        assertTrue(result);
        verify(roomRepository).save(any(Room.class));
    }

    @Test
    @DisplayName("Should handle concurrent blocking attempts")
    void testConcurrentBlockingAttempts() throws InterruptedException {
        // Arrange
        String requestId = "request-123";
        LocalDate endDate = LocalDate.now().plusDays(5);
        when(roomRepository.findById(1L)).thenReturn(Optional.of(testRoom));
        when(roomRepository.save(any(Room.class))).thenReturn(testRoom);

        // Act - Simulate two concurrent attempts
        Thread thread1 = new Thread(() -> 
            roomService.confirmAvailability(1L, requestId, endDate)
        );
        Thread thread2 = new Thread(() -> 
            roomService.confirmAvailability(1L, requestId, endDate)
        );

        thread1.start();
        thread2.start();
        thread1.join();
        thread2.join();

        // Assert - Should handle gracefully
        verify(roomRepository, atLeastOnce()).findById(1L);
    }
}