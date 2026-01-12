package com.hotelbooking.bookingservice.mapper;

import com.hotelbooking.bookingservice.dto.UserDto;
import com.hotelbooking.bookingservice.entity.User;
import org.mapstruct.Mapper;

/**
 * Mapper for User.
 */
@Mapper(componentModel = "spring")
public interface UserMapper {

    UserDto toDto(User user);

    User toEntity(UserDto dto);

}
