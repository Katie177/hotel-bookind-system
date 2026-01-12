package com.hotelbooking.hotelservice.repository;

import com.hotelbooking.hotelservice.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * Repository for Room entity.
 */
@Repository
public interface RoomRepository extends JpaRepository<Room, Long> {

    List<Room> findByHotelId(Long hotelId);

    @Query("SELECT r FROM Room r WHERE r.available = true AND (r.blockedUntil IS NULL OR r.blockedUntil < :beforeDate)")
    List<Room> findAvailableRooms(boolean available, LocalDate beforeDate);

}
