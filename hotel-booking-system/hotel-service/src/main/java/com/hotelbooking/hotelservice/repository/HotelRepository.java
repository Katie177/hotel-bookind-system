package com.hotelbooking.hotelservice.repository;

import com.hotelbooking.hotelservice.entity.Hotel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repository for Hotel entity.
 */
@Repository
public interface HotelRepository extends JpaRepository<Hotel, Long> {

}
