package com.hotelbooking.hotelservice.mapper;

import com.hotelbooking.hotelservice.dto.RoomDto;
import com.hotelbooking.hotelservice.entity.Room;
import org.mapstruct.Mapper;

/**
 * MapStruct mapper for Room entity and DTO conversion.
 */
@Mapper(componentModel = "spring")
public interface RoomMapper {

    default RoomDto toDto(Room room) {
        if (room == null) {
            return null;
        }
        RoomDto dto = new RoomDto();
        dto.setId(room.getId());
        dto.setNumber(room.getNumber());
        dto.setAvailable(room.getAvailable());
        dto.setTimesBooked(room.getTimesBooked());
        if (room.getHotel() != null) {
            dto.setHotelId(room.getHotel().getId());
        }
        return dto;
    }

    default Room toEntity(RoomDto dto) {
        if (dto == null) {
            return null;
        }
        Room room = new Room();
        room.setId(dto.getId());
        room.setNumber(dto.getNumber());
        room.setAvailable(dto.getAvailable());
        room.setTimesBooked(dto.getTimesBooked());
        return room;
    }

}
