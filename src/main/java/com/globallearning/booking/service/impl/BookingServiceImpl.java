package com.globallearning.booking.service.impl;

import com.globallearning.booking.dto.BookingRequestDto;
import com.globallearning.booking.dto.BookingResponseDto;
import com.globallearning.booking.entity.Booking;
import com.globallearning.booking.entity.Offering;
import com.globallearning.booking.entity.User;
import com.globallearning.booking.enums.Role;
import com.globallearning.booking.exception.ValidationException;
import com.globallearning.booking.repository.BookingRepository;
import com.globallearning.booking.repository.OfferingRepository;
import com.globallearning.booking.repository.UserRepository;
import com.globallearning.booking.service.interfaces.BookingService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {

    private final BookingRepository bookingRepository;
    private final OfferingRepository offeringRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public BookingResponseDto createBooking(BookingRequestDto requestDto) {
        return createBooking(requestDto, ZoneId.of("UTC"));
    }

    @Override
    @Transactional
    public BookingResponseDto createBooking(BookingRequestDto requestDto, ZoneId displayZone) {
        User parent = userRepository.findByIdForUpdate(requestDto.getParentId())
                .orElseThrow(() -> new IllegalArgumentException("Parent not found with ID: " + requestDto.getParentId()));

        if (parent.getRole() != Role.PARENT) {
            throw new ValidationException("User with ID " + requestDto.getParentId() + " is not a parent.");
        }

        Offering offering = offeringRepository.findById(requestDto.getOfferingId())
                .orElseThrow(() -> new IllegalArgumentException("Offering not found with ID: " + requestDto.getOfferingId()));

        if (bookingRepository.existsByParent_IdAndOffering_Id(requestDto.getParentId(), requestDto.getOfferingId())) {
            throw new IllegalStateException("Booking failed: Parent already booked this offering.");
        }

        boolean hasConflict = bookingRepository.hasOverlappingSessions(
                requestDto.getParentId(),
                requestDto.getOfferingId()
        );

        if (hasConflict) {
            throw new IllegalStateException("Booking failed: Parent already has a booked session that overlaps with this offering.");
        }

        Booking newBooking = Booking.builder()
                .parent(parent)
                .offering(offering)
                .build();

        try {
            Booking savedBooking = bookingRepository.saveAndFlush(newBooking);
            return mapToResponseDto(savedBooking, offering, displayZone);
        } catch (DataIntegrityViolationException ex) {
            throw new IllegalStateException("Booking failed: Parent already booked this offering.");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponseDto> getBookingsForParent(Long parentId, ZoneId displayZone) {
        return bookingRepository.findByParent_IdOrderByBookingTimeDesc(parentId).stream()
                .map(booking -> mapToResponseDto(booking, booking.getOffering(), displayZone))
                .collect(Collectors.toList());
    }

    private BookingResponseDto mapToResponseDto(Booking booking, Offering offering, ZoneId displayZone) {
        List<BookingResponseDto.SessionScheduleDto> schedule = offering.getSessions().stream()
                .map(session -> BookingResponseDto.SessionScheduleDto.builder()
                        .sessionId(session.getId())
                        .startTime(session.getStartTime())
                        .endTime(session.getEndTime())
                        .startTimeLocal(session.getStartTime().atZone(displayZone))
                        .endTimeLocal(session.getEndTime().atZone(displayZone))
                        .build())
                .collect(Collectors.toList());

        return BookingResponseDto.builder()
                .bookingId(booking.getId())
                .parentId(booking.getParent().getId())
                .offeringId(offering.getId())
                .offeringTitle(offering.getTitle())
                .courseTitle(offering.getCourse().getTitle())
                .bookingTime(booking.getBookingTime())
                .displayTimeZone(displayZone.getId())
                .schedule(schedule)
                .build();
    }
}
