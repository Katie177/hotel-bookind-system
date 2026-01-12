package com.hotelbooking.hotelservice.service;

import com.hotelbooking.hotelservice.dto.RoomDto;
import com.hotelbooking.hotelservice.entity.Hotel;
import com.hotelbooking.hotelservice.entity.Room;
import com.hotelbooking.hotelservice.mapper.RoomMapper;
import com.hotelbooking.hotelservice.repository.HotelRepository;
import com.hotelbooking.hotelservice.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service for managing rooms.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RoomService {

    private final RoomRepository roomRepository;
    private final HotelRepository hotelRepository;
    private final RoomMapper roomMapper;

    @Transactional
    public RoomDto createRoom(RoomDto roomDto) {
        log.info("Creating room with number: {} in hotel: {}", roomDto.getNumber(), roomDto.getHotelId());
        Hotel hotel = hotelRepository.findById(roomDto.getHotelId())
                .orElseThrow(() -> new RuntimeException("Hotel not found with id: " + roomDto.getHotelId()));
        Room room = Room.builder()
                .hotel(hotel)
                .number(roomDto.getNumber())
                .available(true)
                .timesBooked(0L)
                .build();
        Room savedRoom = roomRepository.save(room);
        log.info("Room created with id: {}", savedRoom.getId());
        return roomMapper.toDto(savedRoom);
    }

    @Transactional(readOnly = true)
    public List<RoomDto> getAllRooms() {
        log.debug("Fetching all rooms");
        return roomRepository.findAll()
                .stream()
                .map(roomMapper::toDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<RoomDto> getRecommendedRooms() {
        log.debug("Fetching recommended rooms");
        LocalDate today = LocalDate.now();
        return roomRepository.findAvailableRooms(true, today)
                .stream()
                .sorted((r1, r2) -> {
                    int compareBookings = r1.getTimesBooked().compareTo(r2.getTimesBooked());
                    return compareBookings != 0 ? compareBookings : r1.getId().compareTo(r2.getId());
                })
                .map(roomMapper::toDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public RoomDto getBestAvailableRoom() {
        log.debug("Fetching best available room for auto-select");
        LocalDate today = LocalDate.now();
        List<Room> availableRooms = roomRepository.findAvailableRooms(true, today);
        if (availableRooms.isEmpty()) {
            return null;
        }
        Room bestRoom = availableRooms.stream()
                .min((r1, r2) -> {
                    int compareBookings = r1.getTimesBooked().compareTo(r2.getTimesBooked());
                    return compareBookings != 0 ? compareBookings : r1.getId().compareTo(r2.getId());
                })
                .orElse(null);
        if (bestRoom != null) {
            log.info("Best room selected: id={}, timesBooked={}", bestRoom.getId(), bestRoom.getTimesBooked());
            return roomMapper.toDto(bestRoom);
        }
        return null;
    }

    @Transactional(readOnly = true)
    public RoomDto getRoomById(Long id) {
        log.debug("Fetching room with id: {}", id);
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Room not found with id: " + id));
        return roomMapper.toDto(room);
    }

    @Transactional(readOnly = true)
    public List<RoomDto> getRoomsByHotel(Long hotelId) {
        log.debug("Fetching rooms for hotel: {}", hotelId);
        return roomRepository.findByHotelId(hotelId)
                .stream()
                .map(roomMapper::toDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public boolean confirmAvailability(Long roomId, String requestId, LocalDate endDate) {
        log.info("Confirming availability for room: {} with requestId: {}", roomId, requestId);
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new RuntimeException("Room not found with id: " + roomId));
        if (room.getBlockingRequestId() != null && room.getBlockingRequestId().equals(requestId)) {
            return true;
        }
        if (room.getBlockedUntil() != null && room.getBlockedUntil().isAfter(LocalDate.now())) {
            return false;
        }
        room.setBlockedUntil(endDate);
        room.setBlockingRequestId(requestId);
        roomRepository.save(room);
        return true;
    }

    @Transactional
    public void releaseRoom(Long roomId, String requestId) {
        log.info("Releasing room: {} with requestId: {}", roomId, requestId);
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new RuntimeException("Room not found with id: " + roomId));
        if (room.getBlockingRequestId() != null && room.getBlockingRequestId().equals(requestId)) {
            room.setBlockedUntil(null);
            room.setBlockingRequestId(null);
            roomRepository.save(room);
        }
    }

    @Transactional
    public void incrementBookingCount(Long roomId) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new RuntimeException("Room not found with id: " + roomId));
        room.setTimesBooked(room.getTimesBooked() + 1);
        roomRepository.save(room);
    }

    @Transactional
    public RoomDto updateRoom(Long id, RoomDto roomDto) {
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Room not found with id: " + id));
        if (roomDto.getNumber() != null) room.setNumber(roomDto.getNumber());
        if (roomDto.getAvailable() != null) room.setAvailable(roomDto.getAvailable());
        return roomMapper.toDto(roomRepository.save(room));
    }

    @Transactional
    public void deleteRoom(Long id) {
        roomRepository.deleteById(id);
    }
}
