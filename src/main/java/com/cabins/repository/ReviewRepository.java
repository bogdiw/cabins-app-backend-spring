package com.cabins.repository;

import com.cabins.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {
    Page<Review> findByCabinId(Long cabinId, Pageable pageable);
    List<Review> findByUserId(Long userId);
    boolean existsByCabinIdAndUserId(Long cabinId, Long userId);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.cabin.id = :cabinId")
    Double getAverageRatingForCabin(@Param("cabinId") Long cabinId);
}
