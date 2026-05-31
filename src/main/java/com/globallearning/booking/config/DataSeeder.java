package com.globallearning.booking.config;

import com.globallearning.booking.entity.Course;
import com.globallearning.booking.entity.Offering;
import com.globallearning.booking.entity.Session;
import com.globallearning.booking.entity.User;
import com.globallearning.booking.enums.Role;
import com.globallearning.booking.repository.CourseRepository;
import com.globallearning.booking.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Slf4j
@Component
@Profile("dev") // CRITICAL: This ensures dummy data NEVER loads in production
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (userRepository.count() == 0) {
            User teacher = User.builder()
                    .name("Demo Teacher")
                    .email("teacher@example.com")
                    .password(passwordEncoder.encode("password"))
                    .role(Role.TEACHER)
                    .build();

            User parent = User.builder()
                    .name("Demo Parent")
                    .email("parent@example.com")
                    .password(passwordEncoder.encode("password"))
                    .role(Role.PARENT)
                    .build();

            userRepository.saveAll(List.of(teacher, parent));
            log.info("Seeded demo users: teacher@example.com and parent@example.com");
        }

        // Only run if the database is completely empty
        if (courseRepository.count() == 0) {
            log.info("Database is empty. Seeding dummy data for testing...");
            Long teacherId = userRepository.findByEmail("teacher@example.com")
                    .orElseThrow()
                    .getId();

            // 1. Create a Course
            Course pythonCourse = Course.builder()
                    .title("Introduction to Python")
                    .description("Learn the basics of Python programming.")
                    .build();

            // 2. Create an Offering for that Course
            Offering weekendBatch = Offering.builder()
                    .title("Saturday Python Bootcamp")
                    .teacher(userRepository.findById(teacherId).orElseThrow())
                    .course(pythonCourse)
                    .build();

            // 3. Create two Sessions for that Offering (Tomorrow and Next Week)
            Session session1 = Session.builder()
                    .offering(weekendBatch)
                    .startTime(Instant.now().plus(1, ChronoUnit.DAYS))
                    .endTime(Instant.now().plus(1, ChronoUnit.DAYS).plus(2, ChronoUnit.HOURS))
                    .build();

            Session session2 = Session.builder()
                    .offering(weekendBatch)
                    .startTime(Instant.now().plus(7, ChronoUnit.DAYS))
                    .endTime(Instant.now().plus(7, ChronoUnit.DAYS).plus(2, ChronoUnit.HOURS))
                    .build();

            // 4. Link them together
            weekendBatch.setSessions(List.of(session1, session2));
            pythonCourse.setOfferings(List.of(weekendBatch));

            // 5. Save the top-level entity.
            // Because we used CascadeType.ALL, this automatically saves the Offering and Sessions too!
            courseRepository.save(pythonCourse);

            log.info("Dummy data seeded successfully! Offering ID: 1 is ready to be booked.");
        } else {
            log.info("Database already contains data. Skipping seeder.");
        }
    }
}
