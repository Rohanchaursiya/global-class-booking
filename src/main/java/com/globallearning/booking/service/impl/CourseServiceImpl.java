package com.globallearning.booking.service.impl;

import com.globallearning.booking.dto.CourseRequestDto;
import com.globallearning.booking.dto.CourseResponseDto;
import com.globallearning.booking.entity.Course;
import com.globallearning.booking.repository.CourseRepository;
import com.globallearning.booking.service.interfaces.CourseService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CourseServiceImpl implements CourseService {

    private final CourseRepository courseRepository;

    @Override
    public CourseResponseDto createCourse(CourseRequestDto requestDto) {
        Course course = Course.builder()
                .title(requestDto.getTitle())
                .description(requestDto.getDescription())
                .build();

        Course savedCourse = courseRepository.save(course);
        return mapToDto(savedCourse);
    }

    @Override
    public List<CourseResponseDto> getAllCourses() {
        return courseRepository.findAll().stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    private CourseResponseDto mapToDto(Course course) {
        return CourseResponseDto.builder()
                .id(course.getId())
                .title(course.getTitle())
                .description(course.getDescription())
                .build();
    }
}