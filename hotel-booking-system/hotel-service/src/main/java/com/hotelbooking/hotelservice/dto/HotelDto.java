package com.hotelbooking.hotelservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object for Hotel.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Hotel information")
public class HotelDto {

    @JsonProperty("id")
    @Schema(description = "Hotel ID")
    private Long id;

    @JsonProperty("name")
    @Schema(description = "Hotel name")
    private String name;

    @JsonProperty("address")
    @Schema(description = "Hotel address")
    private String address;

}
