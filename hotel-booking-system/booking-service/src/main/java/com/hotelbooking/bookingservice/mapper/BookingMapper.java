package com.hotelbooking.bookingservice.mapper;

import com.hotelbooking.bookingservice.dto.BookingDto;
import com.hotelbooking.bookingservice.entity.Booking;
import org.mapstruct.Mapper;

/**
 * Mapper for Booking.
 */
@Mapper(componentModel = "spring")
public interface BookingMapper {

    BookingDto toDto(Booking booking);

    Booking toEntity(BookingDto dto);

}
