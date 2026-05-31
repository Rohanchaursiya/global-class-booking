package com.globallearning.booking.service.interfaces;

import com.globallearning.booking.dto.OfferingRequestDto;
import com.globallearning.booking.dto.OfferingResponseDto;

import java.time.ZoneId;
import java.util.List;

public interface OfferingService {
    OfferingResponseDto createOffering(OfferingRequestDto requestDto);
    OfferingResponseDto createOffering(OfferingRequestDto requestDto, ZoneId displayZone);
    OfferingResponseDto addSessions(Long offeringId, List<OfferingRequestDto.SessionRequestDto> sessions, ZoneId displayZone);
    List<OfferingResponseDto> getTeacherOfferings(Long teacherId, ZoneId displayZone);
    List<OfferingResponseDto> getAvailableOfferings(ZoneId displayZone);
}
