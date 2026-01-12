package com.hotelbooking.bookingservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object for Room information from Hotel Service.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Room information")
public class RoomDto {

    @JsonProperty("id")
    @Schema(description = "Room ID")
    private Long id;

    @JsonProperty("hotelId")
    @Schema(description = "Hotel ID")
    private Long hotelId;

    @JsonProperty("number")
    @Schema(description = "Room number")
    private String number;

    @JsonProperty("available")
    @Schema(description = "Whether room is available")
    private Boolean available;

    @JsonProperty("timesBooked")
    @Schema(description = "Number of times room has been booked")
    private Long timesBooked;
}
