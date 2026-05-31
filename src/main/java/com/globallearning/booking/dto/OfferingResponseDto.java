package com.globallearning.booking.dto;

import lombok.*;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OfferingResponseDto {
    private Long id;
    private String title;
    private Long teacherId;
    private Long courseId;
    private String courseTitle;
    private String displayTimeZone;
    private List<SessionResponseDto> sessions;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SessionResponseDto {
        private Long id;
        private Instant startTime;
        private Instant endTime;
        private ZonedDateTime startTimeLocal;
        private ZonedDateTime endTimeLocal;
    }
}
