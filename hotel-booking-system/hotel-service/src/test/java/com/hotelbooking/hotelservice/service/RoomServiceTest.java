package com.hotelbooking.hotelservice.service;

import com.hotelbooking.hotelservice.dto.RoomDto;
import com.hotelbooking.hotelservice.entity.Hotel;
import com.hotelbooking.hotelservice.entity.Room;
import com.hotelbooking.hotelservice.mapper.RoomMapper;
import com.hotelbooking.hotelservice.repository.HotelRepository;
import com.hotelbooking.hotelservice.repository.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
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

@ExtendWith(MockitoExtension.class)
class RoomServiceTest {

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
    private RoomDto testRoomDto;

    @BeforeEach
    void setUp() {
        testHotel = Hotel.builder().id(1L).name("Test Hotel").address("123 Test St").build();
        testRoom = Room.builder().id(1L).hotel(testHotel).number("101").available(true).timesBooked(0L).build();
        testRoomDto = RoomDto.builder().id(1L).hotelId(1L).number("101").available(true).timesBooked(0L).build();
    }

    @Test
    void testCreateRoom() {
        when(hotelRepository.findById(1L)).thenReturn(Optional.of(testHotel));
        when(roomRepository.save(any(Room.class))).thenReturn(testRoom);
        when(roomMapper.toDto(testRoom)).thenReturn(testRoomDto);

        RoomDto result = roomService.createRoom(testRoomDto);

        assertNotNull(result);
        assertEquals("101", result.getNumber());
        verify(roomRepository).save(any(Room.class));
    }

    @Test
    void testConfirmAvailabilitySuccess() {
        when(roomRepository.findById(1L)).thenReturn(Optional.of(testRoom));
        when(roomRepository.save(any(Room.class))).thenReturn(testRoom);

        boolean result = roomService.confirmAvailability(1L, "request-123", LocalDate.now().plusDays(5));

        assertTrue(result);
        verify(roomRepository).save(any(Room.class));
    }

    @Test
    void testConfirmAvailabilityIdempotency() {
        testRoom.setBlockingRequestId("request-123");
        testRoom.setBlockedUntil(LocalDate.now().plusDays(5));
        when(roomRepository.findById(1L)).thenReturn(Optional.of(testRoom));

        boolean result = roomService.confirmAvailability(1L, "request-123", LocalDate.now().plusDays(5));

        assertTrue(result);
        verify(roomRepository, never()).save(any(Room.class));
    }

    @Test
    void testReleaseRoom() {
        testRoom.setBlockingRequestId("request-123");
        when(roomRepository.findById(1L)).thenReturn(Optional.of(testRoom));
        when(roomRepository.save(any(Room.class))).thenReturn(testRoom);

        roomService.releaseRoom(1L, "request-123");

        assertNull(testRoom.getBlockedUntil());
        verify(roomRepository).save(any(Room.class));
    }

    @Test
    void testGetRoomById() {
        when(roomRepository.findById(1L)).thenReturn(Optional.of(testRoom));
        when(roomMapper.toDto(testRoom)).thenReturn(testRoomDto);

        RoomDto result = roomService.getRoomById(1L);

        assertNotNull(result);
        assertEquals("101", result.getNumber());
    }

    @Test
    void testIncrementBookingCount() {
        when(roomRepository.findById(1L)).thenReturn(Optional.of(testRoom));
        when(roomRepository.save(any(Room.class))).thenReturn(testRoom);

        roomService.incrementBookingCount(1L);

        assertEquals(1L, testRoom.getTimesBooked());
        verify(roomRepository).save(any(Room.class));
    }

}
