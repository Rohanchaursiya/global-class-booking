package com.globallearning.booking.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AddSessionsRequestDto {

    private String timeZone;

    @NotEmpty(message = "At least one session is required")
    @Valid
    private List<OfferingRequestDto.SessionRequestDto> sessions;
}
