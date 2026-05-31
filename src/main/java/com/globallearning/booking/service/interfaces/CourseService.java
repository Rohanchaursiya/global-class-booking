package com.globallearning.booking.service.interfaces;

import com.globallearning.booking.dto.CourseRequestDto;
import com.globallearning.booking.dto.CourseResponseDto;

import java.util.List;

public interface CourseService {
    CourseResponseDto createCourse(CourseRequestDto requestDto);
    List<CourseResponseDto> getAllCourses();
}