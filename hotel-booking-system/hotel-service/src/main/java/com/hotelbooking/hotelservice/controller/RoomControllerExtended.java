package com.hotelbooking.hotelservice.controller;

import com.hotelbooking.hotelservice.dto.RoomDto;
import com.hotelbooking.hotelservice.service.RoomService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * Extended REST Controller for Room management with additional endpoints.
 * 
 * Note: This class provides supplementary endpoints to the main RoomController.
 * In production, these should be merged into RoomController.
 */
@Slf4j
@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
@Tag(name = "Rooms", description = "Room management API - Extended")
public class RoomControllerExtended {

    private final RoomService roomService;

    /**
     * Get best available room (with lowest times_booked).
     *
     * @return ResponseEntity with RoomDto of best available room
     */
    @GetMapping("/best-available")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @Operation(summary = "Get best available room (with lowest times_booked)")
    public ResponseEntity<RoomDto> getBestAvailableRoom() {
        log.debug("Getting best available room");
        RoomDto room = roomService.getBestAvailableRoom();
        if (room == null) {
            log.warn("No available rooms found");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        return ResponseEntity.ok(room);
    }

    /**
     * Increment booking count for a room.
     *
     * @param id the room ID
     * @return ResponseEntity with no content
     */
    @PostMapping("/{id}/increment-booked")
    @Operation(summary = "Increment booking count for room")
    public ResponseEntity<Void> incrementBookingCount(@PathVariable Long id) {
        log.info("Incrementing booking count for room: {}", id);
        roomService.incrementBookingCount(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Decrement booking count for a room.
     *
     * @param id the room ID
     * @return ResponseEntity with no content
     */
    @PostMapping("/{id}/decrement-booked")
    @Operation(summary = "Decrement booking count for room")
    public ResponseEntity<Void> decrementBookingCount(@PathVariable Long id) {
        log.info("Decrementing booking count for room: {}", id);
        RoomDto room = roomService.getRoomById(id);
        if (room != null && room.getTimesBooked() > 0) {
            room.setTimesBooked(room.getTimesBooked() - 1);
            roomService.updateRoom(id, room);
        }
        return ResponseEntity.noContent().build();
    }
}