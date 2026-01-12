package com.hotelbooking.hotelservice.service;

import com.hotelbooking.hotelservice.entity.Room;
import com.hotelbooking.hotelservice.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Extended Room Service with additional operations.
 * 
 * Note: In production, these methods should be merged into the main RoomService.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RoomServiceExtended {

    private final RoomRepository roomRepository;

    /**
     * Decrement booking count for a room.
     *
     * @param roomId the room ID
     */
    @Transactional
    public void decrementBookingCount(Long roomId) {
        log.info("Decrementing booking count for room: {}", roomId);
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new RuntimeException("Room not found with id: " + roomId));
        if (room.getTimesBooked() > 0) {
            room.setTimesBooked(room.getTimesBooked() - 1);
            roomRepository.save(room);
        }
    }
}