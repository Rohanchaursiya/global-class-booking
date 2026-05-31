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
public class BookingResponseDto {

    private Long bookingId;
    private Long parentId;
    private Long offeringId;
    private String offeringTitle;
    private String courseTitle;
    private Instant bookingTime;
    private String displayTimeZone;
    private List<SessionScheduleDto> schedule;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SessionScheduleDto {
        private Long sessionId;
        private Instant startTime;
        private Instant endTime;
        private ZonedDateTime startTimeLocal;
        private ZonedDateTime endTimeLocal;
    }
}
