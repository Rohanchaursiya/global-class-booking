package com.globallearning.booking.repository;

import com.globallearning.booking.entity.Booking;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    /**
     * Checks if a parent has any existing bookings that overlap with the sessions
     * of the new offering they are attempting to book.
     * * The logic: (StartA < EndB) AND (EndA > StartB) proves an overlap exists.
     */
    @Query("""
        SELECT CASE WHEN COUNT(b) > 0 THEN true ELSE false END 
        FROM Booking b 
        JOIN b.offering o 
        JOIN o.sessions existingSession 
        WHERE b.parent.id = :parentId 
        AND EXISTS (
            SELECT 1 FROM Session newSession 
            WHERE newSession.offering.id = :newOfferingId 
            AND existingSession.startTime < newSession.endTime 
            AND existingSession.endTime > newSession.startTime
        )
    """)
    boolean hasOverlappingSessions(@Param("parentId") Long parentId, @Param("newOfferingId") Long newOfferingId);

    boolean existsByParent_IdAndOffering_Id(Long parentId, Long offeringId);

    @EntityGraph(attributePaths = {"parent", "offering", "offering.course", "offering.teacher", "offering.sessions"})
    List<Booking> findByParent_IdOrderByBookingTimeDesc(Long parentId);
}
