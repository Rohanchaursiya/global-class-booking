package com.globallearning.booking.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.globallearning.booking.enums.Role;
import com.globallearning.booking.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BookingFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Test
    void shouldExposePublicHomeStatus() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.message").value("Global Class Booking API is running"));
    }

    @Test
    void shouldCreateOfferingViewInParentTimezoneBookAndRejectOverlap() throws Exception {
        String teacherToken = register("Teacher One", "teacher-flow@example.com", Role.TEACHER);
        String secondTeacherToken = register("Teacher Two", "teacher-two-flow@example.com", Role.TEACHER);
        String parentToken = register("Parent One", "parent-flow@example.com", Role.PARENT);
        Long teacherId = userRepository.findByEmail("teacher-flow@example.com").orElseThrow().getId();
        Long secondTeacherId = userRepository.findByEmail("teacher-two-flow@example.com").orElseThrow().getId();
        Long parentId = userRepository.findByEmail("parent-flow@example.com").orElseThrow().getId();

        Long courseId = createCourse(teacherToken, "Minecraft Coding");
        Long secondCourseId = createCourse(teacherToken, "Roblox Game Design");

        Long firstOfferingId = createOffering(
                teacherToken,
                "Saturday Batch",
                teacherId,
                courseId,
                "2026-06-06T18:00:00",
                "2026-06-06T19:00:00"
        );

        mockMvc.perform(get("/api/v1/parents/offerings")
                        .param("timeZone", "America/New_York")
                        .header("Authorization", bearer(parentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].displayTimeZone").value("America/New_York"))
                .andExpect(jsonPath("$[0].sessions[0].startTimeLocal").value("2026-06-06T08:30:00-04:00"));

        mockMvc.perform(post("/api/v1/parents/bookings")
                        .param("timeZone", "America/New_York")
                        .header("Authorization", bearer(parentToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "parentId": %d,
                                  "offeringId": %d
                                }
                                """.formatted(parentId, firstOfferingId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.parentId").value(parentId))
                .andExpect(jsonPath("$.displayTimeZone").value("America/New_York"));

        Long overlappingOfferingId = createOffering(
                secondTeacherToken,
                "Overlap Batch",
                secondTeacherId,
                secondCourseId,
                "2026-06-06T18:30:00",
                "2026-06-06T19:30:00"
        );

        mockMvc.perform(post("/api/v1/parents/bookings")
                        .header("Authorization", bearer(parentToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "parentId": %d,
                                  "offeringId": %d
                                }
                                """.formatted(parentId, overlappingOfferingId)))
                .andExpect(status().isConflict());
    }

    private String register(String name, String email, Role role) throws Exception {
        String response = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "%s",
                                  "email": "%s",
                                  "password": "password",
                                  "role": "%s"
                                }
                                """.formatted(name, email, role)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return objectMapper.readTree(response).get("token").asText();
    }

    private Long createCourse(String token, String title) throws Exception {
        String response = mockMvc.perform(post("/api/v1/courses")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "%s",
                                  "description": "Test course"
                                }
                                """.formatted(title)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return objectMapper.readTree(response).get("id").asLong();
    }

    private Long createOffering(
            String token,
            String title,
            Long teacherId,
            Long courseId,
            String startDateTime,
            String endDateTime
    ) throws Exception {
        String response = mockMvc.perform(post("/api/v1/teachers/offerings")
                        .param("timeZone", "Asia/Kolkata")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "%s",
                                  "teacherId": %d,
                                  "courseId": %d,
                                  "timeZone": "Asia/Kolkata",
                                  "sessions": [
                                    {
                                      "startDateTime": "%s",
                                      "endDateTime": "%s"
                                    }
                                  ]
                                }
                                """.formatted(title, teacherId, courseId, startDateTime, endDateTime)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return objectMapper.readTree(response).get("id").asLong();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
