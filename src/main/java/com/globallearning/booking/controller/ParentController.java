package com.globallearning.booking.controller;

import com.globallearning.booking.dto.BookingRequestDto;
import com.globallearning.booking.dto.BookingResponseDto;
import com.globallearning.booking.dto.OfferingResponseDto;
import com.globallearning.booking.service.interfaces.BookingService;
import com.globallearning.booking.service.interfaces.OfferingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.ZoneId;
import java.util.List;

@RestController
@RequestMapping("/api/v1/parents")
@RequiredArgsConstructor
public class ParentController {

    private final OfferingService offeringService;
    private final BookingService bookingService;

    @GetMapping("/offerings")
    public ResponseEntity<List<OfferingResponseDto>> getAvailableOfferings(
            @RequestParam(defaultValue = "UTC") String timeZone
    ) {
        return ResponseEntity.ok(offeringService.getAvailableOfferings(ZoneId.of(timeZone)));
    }

    @PostMapping("/bookings")
    public ResponseEntity<BookingResponseDto> bookOffering(
            @Valid @RequestBody BookingRequestDto requestDto,
            @RequestParam(defaultValue = "UTC") String timeZone
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bookingService.createBooking(requestDto, ZoneId.of(timeZone)));
    }

    @GetMapping("/{parentId}/bookings")
    public ResponseEntity<List<BookingResponseDto>> getBookings(
            @PathVariable Long parentId,
            @RequestParam(defaultValue = "UTC") String timeZone
    ) {
        return ResponseEntity.ok(bookingService.getBookingsForParent(parentId, ZoneId.of(timeZone)));
    }
}
