package com.globallearning.booking.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingRequestDto {

    @NotNull(message = "Parent ID is required")
    private Long parentId;

    @NotNull(message = "Offering ID is required")
    private Long offeringId;
}