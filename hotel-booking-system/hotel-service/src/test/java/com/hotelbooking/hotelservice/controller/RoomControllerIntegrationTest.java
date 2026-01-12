package com.hotelbooking.hotelservice.controller;

import com.hotelbooking.hotelservice.entity.Hotel;
import com.hotelbooking.hotelservice.entity.Room;
import com.hotelbooking.hotelservice.repository.HotelRepository;
import com.hotelbooking.hotelservice.repository.RoomRepository;
import com.hotelbooking.hotelservice.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class RoomControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private HotelRepository hotelRepository;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    private String userToken;
    private String adminToken;
    private Hotel testHotel;

    @BeforeEach
    void setUp() {
        roomRepository.deleteAll();
        hotelRepository.deleteAll();

        testHotel = Hotel.builder().name("Test Hotel").address("123 Test St").build();
        hotelRepository.save(testHotel);

        Room room1 = Room.builder().hotel(testHotel).number("101").available(true).timesBooked(0L).build();
        roomRepository.save(room1);

        userToken = jwtTokenProvider.generateToken("testuser", "USER");
        adminToken = jwtTokenProvider.generateToken("admin", "ADMIN");
    }

    @Test
    void testGetAllRooms() throws Exception {
        mockMvc.perform(get("/api/rooms")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));
    }

    @Test
    void testGetRecommendedRooms() throws Exception {
        mockMvc.perform(get("/api/rooms/recommend")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(0))));
    }

    @Test
    void testCreateRoom() throws Exception {
        mockMvc.perform(post("/api/rooms")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"hotelId\": " + testHotel.getId() + ", \"number\": \"102\", \"available\": true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()));
    }

    @Test
    void testConfirmAvailability() throws Exception {
        Room room = roomRepository.findAll().get(0);
        LocalDate endDate = LocalDate.now().plusDays(5);

        mockMvc.perform(post("/api/rooms/" + room.getId() + "/confirm-availability")
                .header("Authorization", "Bearer " + userToken)
                .param("requestId", "test-request")
                .param("endDate", endDate.toString())
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().string("true"));
    }

    @Test
    void testUnauthorizedCreateRoom() throws Exception {
        mockMvc.perform(post("/api/rooms")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"hotelId\": 1, \"number\": \"103\", \"available\": true}"))
                .andExpect(status().isForbidden());
    }

}
