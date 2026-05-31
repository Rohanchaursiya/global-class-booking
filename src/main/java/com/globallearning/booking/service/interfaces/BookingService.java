package com.globallearning.booking.service.interfaces;

import com.globallearning.booking.dto.BookingRequestDto;
import com.globallearning.booking.dto.BookingResponseDto;

import java.time.ZoneId;
import java.util.List;

public interface BookingService {
    BookingResponseDto createBooking(BookingRequestDto requestDto);
    BookingResponseDto createBooking(BookingRequestDto requestDto, ZoneId displayZone);
    List<BookingResponseDto> getBookingsForParent(Long parentId, ZoneId displayZone);
}
