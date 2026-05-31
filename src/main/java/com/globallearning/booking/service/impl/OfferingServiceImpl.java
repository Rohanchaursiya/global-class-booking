package com.globallearning.booking.service.impl;

import com.globallearning.booking.dto.OfferingRequestDto;
import com.globallearning.booking.dto.OfferingResponseDto;
import com.globallearning.booking.entity.Course;
import com.globallearning.booking.entity.Offering;
import com.globallearning.booking.entity.Session;
import com.globallearning.booking.entity.User;
import com.globallearning.booking.enums.Role;
import com.globallearning.booking.exception.ValidationException;
import com.globallearning.booking.repository.CourseRepository;
import com.globallearning.booking.repository.OfferingRepository;
import com.globallearning.booking.repository.UserRepository;
import com.globallearning.booking.service.interfaces.OfferingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OfferingServiceImpl implements OfferingService {

    private final OfferingRepository offeringRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public OfferingResponseDto createOffering(OfferingRequestDto requestDto) {
        return createOffering(requestDto, ZoneId.of("UTC"));
    }

    @Override
    @Transactional
    public OfferingResponseDto createOffering(OfferingRequestDto requestDto, ZoneId displayZone) {
        Course course = courseRepository.findById(requestDto.getCourseId())
                .orElseThrow(() -> new IllegalArgumentException("Course not found with ID: " + requestDto.getCourseId()));
        User teacher = getTeacher(requestDto.getTeacherId());

        ZoneId sourceZone = resolveZone(requestDto.getTimeZone(), displayZone);
        List<ResolvedSession> resolvedSessions = resolveSessions(requestDto.getSessions(), sourceZone);

        validateSessionRanges(resolvedSessions);
        for (ResolvedSession newSession : resolvedSessions) {
            List<Offering> overlapping = offeringRepository.findOverlappingOfferingsForTeacher(
                    requestDto.getTeacherId(),
                    newSession.startTime(),
                    newSession.endTime()
            );

            if (!overlapping.isEmpty()) {
                throw new ValidationException(
                        "The requested session overlaps with an existing offering: " + overlapping.get(0).getTitle()
                );
            }
        }

        Offering offering = Offering.builder()
                .title(requestDto.getTitle())
                .teacher(teacher)
                .course(course)
                .build();

        List<Session> sessions = resolvedSessions.stream()
                .map(sessionDto -> Session.builder()
                        .offering(offering)
                        .startTime(sessionDto.startTime())
                        .endTime(sessionDto.endTime())
                .build())
                .collect(Collectors.toList());

        offering.setSessions(sessions);

        Offering savedOffering = offeringRepository.save(offering);
        return mapToDto(savedOffering, displayZone);
    }

    @Override
    @Transactional
    public OfferingResponseDto addSessions(Long offeringId, List<OfferingRequestDto.SessionRequestDto> sessionRequests, ZoneId displayZone) {
        Offering offering = offeringRepository.findById(offeringId)
                .orElseThrow(() -> new IllegalArgumentException("Offering not found with ID: " + offeringId));
        User teacher = getTeacher(offering.getTeacher().getId());

        List<ResolvedSession> resolvedSessions = resolveSessions(sessionRequests, displayZone);
        validateSessionRanges(resolvedSessions);
        validateInternalOverlaps(offering.getSessions(), resolvedSessions);

        for (ResolvedSession newSession : resolvedSessions) {
            List<Offering> overlapping = offeringRepository.findOverlappingOfferingsForTeacherExcludingOffering(
                    teacher.getId(),
                    offeringId,
                    newSession.startTime(),
                    newSession.endTime()
            );

            if (!overlapping.isEmpty()) {
                throw new ValidationException(
                        "The requested session overlaps with an existing offering: " + overlapping.get(0).getTitle()
                );
            }
        }

        List<Session> newSessions = resolvedSessions.stream()
                .map(sessionDto -> Session.builder()
                        .offering(offering)
                        .startTime(sessionDto.startTime())
                        .endTime(sessionDto.endTime())
                        .build())
                .toList();

        offering.getSessions().addAll(newSessions);
        return mapToDto(offeringRepository.save(offering), displayZone);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OfferingResponseDto> getTeacherOfferings(Long teacherId, ZoneId displayZone) {
        return offeringRepository.findByTeacher_IdOrderByIdDesc(teacherId).stream()
                .map(offering -> mapToDto(offering, displayZone))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<OfferingResponseDto> getAvailableOfferings(ZoneId displayZone) {
        return offeringRepository.findUpcomingOfferings(Instant.now()).stream()
                .map(offering -> mapToDto(offering, displayZone))
                .collect(Collectors.toList());
    }

    private OfferingResponseDto mapToDto(Offering offering, ZoneId displayZone) {
        List<OfferingResponseDto.SessionResponseDto> sessionDtos = offering.getSessions().stream()
                .map(session -> OfferingResponseDto.SessionResponseDto.builder()
                        .id(session.getId())
                        .startTime(session.getStartTime())
                        .endTime(session.getEndTime())
                        .startTimeLocal(session.getStartTime().atZone(displayZone))
                        .endTimeLocal(session.getEndTime().atZone(displayZone))
                        .build())
                .collect(Collectors.toList());

        return OfferingResponseDto.builder()
                .id(offering.getId())
                .title(offering.getTitle())
                .teacherId(offering.getTeacher().getId())
                .courseId(offering.getCourse().getId())
                .courseTitle(offering.getCourse().getTitle())
                .displayTimeZone(displayZone.getId())
                .sessions(sessionDtos)
                .build();
    }

    private void validateSessionRanges(List<ResolvedSession> sessions) {
        for (ResolvedSession session : sessions) {
            if (!session.startTime().isBefore(session.endTime())) {
                throw new ValidationException("Session start time must be before end time.");
            }
        }
        validateInternalOverlaps(List.of(), sessions);
    }

    private void validateInternalOverlaps(List<Session> existingSessions, List<ResolvedSession> newSessions) {
        for (int i = 0; i < newSessions.size(); i++) {
            ResolvedSession current = newSessions.get(i);

            for (Session existing : existingSessions) {
                if (overlaps(existing.getStartTime(), existing.getEndTime(), current.startTime(), current.endTime())) {
                    throw new ValidationException("The requested session overlaps with another session in this offering.");
                }
            }

            for (int j = i + 1; j < newSessions.size(); j++) {
                ResolvedSession next = newSessions.get(j);
                if (overlaps(current.startTime(), current.endTime(), next.startTime(), next.endTime())) {
                    throw new ValidationException("The request contains overlapping sessions.");
                }
            }
        }
    }

    private List<ResolvedSession> resolveSessions(List<OfferingRequestDto.SessionRequestDto> sessions, ZoneId defaultZone) {
        return sessions.stream()
                .map(session -> resolveSession(session, defaultZone))
                .toList();
    }

    private ResolvedSession resolveSession(OfferingRequestDto.SessionRequestDto session, ZoneId defaultZone) {
        if (session.getStartTime() != null && session.getEndTime() != null) {
            return new ResolvedSession(session.getStartTime(), session.getEndTime());
        }

        if (session.getStartDateTime() == null || session.getEndDateTime() == null) {
            throw new ValidationException("Each session requires either startTime/endTime in UTC or startDateTime/endDateTime with a timezone.");
        }

        ZoneId sessionZone = resolveZone(session.getTimeZone(), defaultZone);
        return new ResolvedSession(
                session.getStartDateTime().atZone(sessionZone).toInstant(),
                session.getEndDateTime().atZone(sessionZone).toInstant()
        );
    }

    private ZoneId resolveZone(String timeZone, ZoneId fallback) {
        if (timeZone == null || timeZone.isBlank()) {
            return fallback;
        }

        try {
            return ZoneId.of(timeZone);
        } catch (DateTimeException ex) {
            throw new ValidationException("Invalid time zone: " + timeZone);
        }
    }

    private User getTeacher(Long teacherId) {
        User teacher = userRepository.findById(teacherId)
                .orElseThrow(() -> new IllegalArgumentException("Teacher not found with ID: " + teacherId));

        if (teacher.getRole() != Role.TEACHER) {
            throw new ValidationException("User with ID " + teacherId + " is not a teacher.");
        }

        return teacher;
    }

    private boolean overlaps(Instant firstStart, Instant firstEnd, Instant secondStart, Instant secondEnd) {
        return firstStart.isBefore(secondEnd) && firstEnd.isAfter(secondStart);
    }

    private record ResolvedSession(Instant startTime, Instant endTime) {
    }
}
