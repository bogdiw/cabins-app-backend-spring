package com.cabins.repository;

import com.cabins.entity.Cabin;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface CabinRepository extends JpaRepository<Cabin, Long> {
    List<Cabin> findByOwnerId(Long ownerId);

    @Query("SELECT c FROM Cabin c WHERE LOWER(c.name) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(c.location) LIKE LOWER(CONCAT('%', :query, '%'))")
    Page<Cabin> searchCabins(@Param("query") String query, Pageable pageable);

    Page<Cabin> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
