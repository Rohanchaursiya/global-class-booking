package com.globallearning.booking.controller;

import com.globallearning.booking.dto.BookingRequestDto;
import com.globallearning.booking.dto.BookingResponseDto;
import com.globallearning.booking.service.interfaces.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.ZoneId;
import java.util.List;

@RestController
@RequestMapping("/api/v1/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    /**
     * POST /api/v1/bookings
     * Creates a new booking for a parent and checks for time conflicts.
     */
    @PostMapping
    public ResponseEntity<BookingResponseDto> createBooking(
            @Valid @RequestBody BookingRequestDto requestDto,
            @RequestParam(defaultValue = "UTC") String timeZone
    ) {

        BookingResponseDto response = bookingService.createBooking(requestDto, ZoneId.of(timeZone));

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/parent/{parentId}")
    public ResponseEntity<List<BookingResponseDto>> getBookingsForParent(
            @PathVariable Long parentId,
            @RequestParam(defaultValue = "UTC") String timeZone
    ) {
        return ResponseEntity.ok(bookingService.getBookingsForParent(parentId, ZoneId.of(timeZone)));
    }
}
