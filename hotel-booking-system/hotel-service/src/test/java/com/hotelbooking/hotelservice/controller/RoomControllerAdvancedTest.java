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

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Advanced integration tests for Room Controller.
 * 
 * Tests:
 * - Load distribution across rooms
 * - Recommended rooms ordering by times_booked
 * - Blocking and releasing rooms
 * - Access control
 */
@SpringBootTest
@AutoConfigureMockMvc
class RoomControllerAdvancedTest {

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

        testHotel = Hotel.builder()
                .name("Test Hotel")
                .address("123 Test St")
                .build();
        hotelRepository.save(testHotel);

        // Create rooms with different booking counts for load distribution testing
        for (int i = 0; i < 5; i++) {
            Room room = Room.builder()
                    .hotel(testHotel)
                    .number("10" + i)
                    .available(true)
                    .timesBooked((long) i)
                    .build();
            roomRepository.save(room);
        }

        userToken = jwtTokenProvider.generateToken("testuser", "USER");
        adminToken = jwtTokenProvider.generateToken("admin", "ADMIN");
    }

    @Test
    void testGetRecommendedRoomsSortedByTimesBooked() throws Exception {
        mockMvc.perform(get("/api/rooms/recommend")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$[0].timesBooked", is(0)))
                .andExpect(jsonPath("$[1].timesBooked", is(1)))
                .andExpect(jsonPath("$[2].timesBooked", is(2)));
    }

    @Test
    void testBestAvailableRoomHasLowestBookings() throws Exception {
        mockMvc.perform(get("/api/rooms/best-available")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timesBooked", is(0)));
    }

    @Test
    void testConfirmAvailabilityBlocksRoom() throws Exception {
        Room room = roomRepository.findAll().get(0);
        String requestId = "request-123";
        String endDate = "2024-01-20";

        mockMvc.perform(post("/api/rooms/" + room.getId() + "/confirm-availability")
                .header("Authorization", "Bearer " + userToken)
                .param("requestId", requestId)
                .param("endDate", endDate)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", is(true)));

        // Verify room is blocked
        Room blockedRoom = roomRepository.findById(room.getId()).orElse(null);
        assert blockedRoom != null;
        assert blockedRoom.getBlockingRequestId().equals(requestId);
    }

    @Test
    void testConfirmAvailabilityIdempotent() throws Exception {
        Room room = roomRepository.findAll().get(0);
        String requestId = "request-123";
        String endDate = "2024-01-20";

        // First call
        mockMvc.perform(post("/api/rooms/" + room.getId() + "/confirm-availability")
                .header("Authorization", "Bearer " + userToken)
                .param("requestId", requestId)
                .param("endDate", endDate)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", is(true)));

        // Second call with same requestId should return success
        mockMvc.perform(post("/api/rooms/" + room.getId() + "/confirm-availability")
                .header("Authorization", "Bearer " + userToken)
                .param("requestId", requestId)
                .param("endDate", endDate)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", is(true)));
    }

    @Test
    void testReleaseRoomUnblocks() throws Exception {
        Room room = roomRepository.findAll().get(0);
        String requestId = "request-123";

        // Block room
        mockMvc.perform(post("/api/rooms/" + room.getId() + "/confirm-availability")
                .header("Authorization", "Bearer " + userToken)
                .param("requestId", requestId)
                .param("endDate", "2024-01-20")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        // Release room
        mockMvc.perform(post("/api/rooms/" + room.getId() + "/release")
                .header("Authorization", "Bearer " + userToken)
                .param("requestId", requestId)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());

        // Verify room is not blocked
        Room unlockedRoom = roomRepository.findById(room.getId()).orElse(null);
        assert unlockedRoom != null;
        assert unlockedRoom.getBlockingRequestId() == null;
    }

    @Test
    void testIncrementBookingCount() throws Exception {
        Room room = roomRepository.findAll().get(0);
        long initialCount = room.getTimesBooked();

        mockMvc.perform(post("/api/rooms/" + room.getId() + "/increment-booked")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());

        Room updatedRoom = roomRepository.findById(room.getId()).orElse(null);
        assert updatedRoom != null;
        assert updatedRoom.getTimesBooked() == initialCount + 1;
    }

    @Test
    void testAdminOnlyCanCreateRoom() throws Exception {
        String requestBody = "{\"hotelId\": " + testHotel.getId() + ", \"number\": \"999\", \"available\": true}";

        // User cannot create room
        mockMvc.perform(post("/api/rooms")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isForbidden());

        // Admin can create room
        mockMvc.perform(post("/api/rooms")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isCreated());
    }

    @Test
    void testLoadDistributionPreventsSingleRoomBottleneck() throws Exception {
        // Get recommended rooms multiple times
        // Verify rooms are suggested in order of least bookings
        mockMvc.perform(get("/api/rooms/recommend")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].timesBooked", is(0)))  // Least booked
                .andExpect(jsonPath("$[0].id", notNullValue()))
                .andExpect(jsonPath("$[1].timesBooked", is(1)))
                .andExpect(jsonPath("$[2].timesBooked", is(2)));
    }

    @Test
    void testUnauthorizedAccessDenied() throws Exception {
        mockMvc.perform(get("/api/rooms")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());  // Changed from 401 to 403 since no token means forbidden
    }
}