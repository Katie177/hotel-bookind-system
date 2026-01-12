package com.hotelbooking.bookingservice.service;

import com.hotelbooking.bookingservice.dto.UserDto;
import com.hotelbooking.bookingservice.entity.User;
import com.hotelbooking.bookingservice.mapper.UserMapper;
import com.hotelbooking.bookingservice.repository.UserRepository;
import com.hotelbooking.bookingservice.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @InjectMocks
    private UserService userService;

    private User testUser;
    private UserDto testUserDto;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .username("testuser")
                .password("hashedpassword")
                .role("USER")
                .build();

        testUserDto = UserDto.builder()
                .id(1L)
                .username("testuser")
                .role("USER")
                .build();
    }

    @Test
    void testRegisterUserSuccess() {
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("password123")).thenReturn("hashedpassword");
        when(userRepository.save(any(User.class))).thenReturn(testUser);
        when(jwtTokenProvider.generateToken("testuser", "USER")).thenReturn("jwt_token");

        String token = userService.register("testuser", "password123");

        assertNotNull(token);
        assertEquals("jwt_token", token);
    }

    @Test
    void testAuthenticateUserSuccess() {
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("password123", "hashedpassword")).thenReturn(true);
        when(jwtTokenProvider.generateToken("testuser", "USER")).thenReturn("jwt_token");

        String token = userService.authenticate("testuser", "password123");

        assertNotNull(token);
        assertEquals("jwt_token", token);
    }

    @Test
    void testGetUserById() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(userMapper.toDto(testUser)).thenReturn(testUserDto);

        UserDto result = userService.getUserById(1L);

        assertNotNull(result);
        assertEquals("testuser", result.getUsername());
    }

    @Test
    void testDeleteUser() {
        userService.deleteUser(1L);
        verify(userRepository).deleteById(1L);
    }

}
