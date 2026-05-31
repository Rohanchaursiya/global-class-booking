package com.globallearning.booking.service;

import com.globallearning.booking.dto.OfferingRequestDto;
import com.globallearning.booking.entity.Course;
import com.globallearning.booking.entity.Offering;
import com.globallearning.booking.entity.Session;
import com.globallearning.booking.entity.User;
import com.globallearning.booking.enums.Role;
import com.globallearning.booking.exception.ValidationException;
import com.globallearning.booking.repository.CourseRepository;
import com.globallearning.booking.repository.OfferingRepository;
import com.globallearning.booking.repository.UserRepository;
import com.globallearning.booking.service.impl.OfferingServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class OfferingServiceImplTest {

    @Mock
    private OfferingRepository offeringRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private OfferingServiceImpl offeringService;

    private OfferingRequestDto duplicateRequest;
    private Course mockCourse;
    private User mockTeacher;

    @BeforeEach
    void setUp() {
        mockCourse = new Course();
        mockCourse.setId(1L);
        mockCourse.setTitle("Advanced Java");

        mockTeacher = User.builder()
                .id(42L)
                .name("Teacher")
                .email("teacher@example.com")
                .password("password")
                .role(Role.TEACHER)
                .build();

        OfferingRequestDto.SessionRequestDto sessionRequest = OfferingRequestDto.SessionRequestDto.builder()
                .startTime(Instant.parse("2026-06-01T10:00:00Z")) // 10:00 AM UTC
                .endTime(Instant.parse("2026-06-01T11:00:00Z"))   // 11:00 AM UTC
                .build();

        duplicateRequest = OfferingRequestDto.builder()
                .title("Saturday Batch")
                .courseId(1L)
                .teacherId(42L)
                .sessions(List.of(sessionRequest))
                .build();
    }

    @Test
    void shouldThrowExceptionWhenTimeSlotIsOverlapping() {
        // Arrange: Mock course verification
        when(courseRepository.findById(1L)).thenReturn(Optional.of(mockCourse));
        when(userRepository.findById(42L)).thenReturn(Optional.of(mockTeacher));

        // Arrange: Setup a conflicting DB record (09:30 AM to 10:30 AM)
        Session existingSession = new Session();
        existingSession.setStartTime(Instant.parse("2026-06-01T09:30:00Z"));
        existingSession.setEndTime(Instant.parse("2026-06-01T10:30:00Z"));

        Offering existingOffering = Offering.builder()
                .id(101L)
                .title("Existing Overlapping Batch")
                .teacher(mockTeacher)
                .course(mockCourse)
                .sessions(new ArrayList<>(List.of(existingSession)))
                .build();

        existingSession.setOffering(existingOffering);

        when(offeringRepository.findOverlappingOfferingsForTeacher(
                42L,
                Instant.parse("2026-06-01T10:00:00Z"),
                Instant.parse("2026-06-01T11:00:00Z")
        )).thenReturn(List.of(existingOffering));

        assertThrows(ValidationException.class, () -> {
            offeringService.createOffering(duplicateRequest);
        });
    }
}
