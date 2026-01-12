package com.hotelbooking.hotelservice.mapper;

import com.hotelbooking.hotelservice.dto.HotelDto;
import com.hotelbooking.hotelservice.entity.Hotel;
import org.mapstruct.Mapper;

/**
 * MapStruct mapper for Hotel entity and DTO conversion.
 */
@Mapper(componentModel = "spring")
public interface HotelMapper {

    HotelDto toDto(Hotel hotel);

    Hotel toEntity(HotelDto dto);

}
