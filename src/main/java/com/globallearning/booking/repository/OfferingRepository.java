package com.globallearning.booking.repository;

import com.globallearning.booking.entity.Offering;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface OfferingRepository extends JpaRepository<Offering, Long> {

    /**
     * Checks if this teacher already has a session that overlaps with the given time range.
     */
    @Query("SELECT DISTINCT o FROM Offering o JOIN o.sessions s " +
            "WHERE o.teacher.id = :teacherId AND s.startTime < :endTime AND s.endTime > :startTime")
    List<Offering> findOverlappingOfferingsForTeacher(
            @Param("teacherId") Long teacherId,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime
    );

    @Query("SELECT DISTINCT o FROM Offering o JOIN o.sessions s " +
            "WHERE o.teacher.id = :teacherId AND o.id <> :offeringId " +
            "AND s.startTime < :endTime AND s.endTime > :startTime")
    List<Offering> findOverlappingOfferingsForTeacherExcludingOffering(
            @Param("teacherId") Long teacherId,
            @Param("offeringId") Long offeringId,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime
    );

    @EntityGraph(attributePaths = {"course", "teacher", "sessions"})
    List<Offering> findByTeacher_IdOrderByIdDesc(Long teacherId);

    @EntityGraph(attributePaths = {"course", "teacher", "sessions"})
    @Query("SELECT DISTINCT o FROM Offering o JOIN o.sessions s WHERE s.endTime > :now ORDER BY o.id DESC")
    List<Offering> findUpcomingOfferings(@Param("now") Instant now);
}
