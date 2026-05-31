package com.globallearning.booking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.Valid;
import lombok.*;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OfferingRequestDto {

    @NotBlank(message = "Offering title is required")
    private String title;

    @NotNull(message = "Teacher ID is required")
    private Long teacherId;

    @NotNull(message = "Course ID is required")
    private Long courseId;

    private String timeZone;

    @NotEmpty(message = "An offering must have at least one session")
    @Valid
    private List<SessionRequestDto> sessions;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SessionRequestDto {
        private Instant startTime;

        private Instant endTime;

        private LocalDateTime startDateTime;

        private LocalDateTime endDateTime;

        private String timeZone;
    }
}
