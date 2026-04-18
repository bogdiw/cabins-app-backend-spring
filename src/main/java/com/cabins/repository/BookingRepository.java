package com.cabins.repository;

import com.cabins.entity.Booking;
import com.cabins.entity.BookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {
    Page<Booking> findByUserId(Long userId, Pageable pageable);
    List<Booking> findByCabinId(Long cabinId);
    List<Booking> findByUserIdAndStatus(Long userId, BookingStatus status);

    @Query("SELECT b FROM Booking b WHERE b.cabin.id = :cabinId AND b.status != 'CANCELLED' AND NOT (b.endDate <= :startDate OR b.startDate >= :endDate)")
    List<Booking> findConflictingBookings(
        @Param("cabinId") Long cabinId,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );
}
