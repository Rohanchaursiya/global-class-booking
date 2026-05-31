package com.globallearning.booking.controller;

import com.globallearning.booking.dto.AddSessionsRequestDto;
import com.globallearning.booking.dto.OfferingRequestDto;
import com.globallearning.booking.dto.OfferingResponseDto;
import com.globallearning.booking.service.interfaces.OfferingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.ZoneId;
import java.util.List;

@RestController
@RequestMapping("/api/v1/teachers")
@RequiredArgsConstructor
public class TeacherController {

    private final OfferingService offeringService;

    @PostMapping("/offerings")
    public ResponseEntity<OfferingResponseDto> createOffering(
            @Valid @RequestBody OfferingRequestDto requestDto,
            @RequestParam(defaultValue = "UTC") String timeZone
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(offeringService.createOffering(requestDto, ZoneId.of(timeZone)));
    }

    @PostMapping("/offerings/{offeringId}/sessions")
    public ResponseEntity<OfferingResponseDto> addSessions(
            @PathVariable Long offeringId,
            @Valid @RequestBody AddSessionsRequestDto requestDto,
            @RequestParam(defaultValue = "UTC") String timeZone
    ) {
        ZoneId sessionZone = requestDto.getTimeZone() == null || requestDto.getTimeZone().isBlank()
                ? ZoneId.of(timeZone)
                : ZoneId.of(requestDto.getTimeZone());
        return ResponseEntity.ok(offeringService.addSessions(offeringId, requestDto.getSessions(), sessionZone));
    }

    @GetMapping("/{teacherId}/offerings")
    public ResponseEntity<List<OfferingResponseDto>> getTeacherOfferings(
            @PathVariable Long teacherId,
            @RequestParam(defaultValue = "UTC") String timeZone
    ) {
        return ResponseEntity.ok(offeringService.getTeacherOfferings(teacherId, ZoneId.of(timeZone)));
    }
}
