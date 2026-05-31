package com.globallearning.booking.service;

import com.globallearning.booking.dto.BookingRequestDto;
import com.globallearning.booking.entity.Course;
import com.globallearning.booking.entity.Offering;
import com.globallearning.booking.entity.User;
import com.globallearning.booking.enums.Role;
import com.globallearning.booking.repository.BookingRepository;
import com.globallearning.booking.repository.OfferingRepository;
import com.globallearning.booking.repository.UserRepository;
import com.globallearning.booking.service.impl.BookingServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceImplTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private OfferingRepository offeringRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private BookingServiceImpl bookingService;

    @Test
    void shouldRejectBookingWhenParentHasOverlappingSession() {
        User parent = User.builder()
                .id(10L)
                .name("Parent")
                .email("parent@example.com")
                .password("password")
                .role(Role.PARENT)
                .build();

        Course course = Course.builder()
                .id(1L)
                .title("Python Coding")
                .build();

        Offering offering = Offering.builder()
                .id(20L)
                .title("Saturday Batch")
                .course(course)
                .build();

        BookingRequestDto request = BookingRequestDto.builder()
                .parentId(10L)
                .offeringId(20L)
                .build();

        when(userRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(parent));
        when(offeringRepository.findById(20L)).thenReturn(Optional.of(offering));
        when(bookingRepository.existsByParent_IdAndOffering_Id(10L, 20L)).thenReturn(false);
        when(bookingRepository.hasOverlappingSessions(10L, 20L)).thenReturn(true);

        assertThrows(IllegalStateException.class, () -> bookingService.createBooking(request));
    }
}
