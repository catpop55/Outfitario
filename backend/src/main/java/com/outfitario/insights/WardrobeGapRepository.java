package com.outfitario.insights;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface WardrobeGapRepository extends JpaRepository<WardrobeGap, Long> {

    @EntityGraph(attributePaths = "essentialItem")
    List<WardrobeGap> findByUserIdAndStatus(Long userId, String status);

    @Modifying
    @Query("delete from WardrobeGap g where g.userId = :userId and g.status = :status")
    int deleteByUserIdAndStatus(@Param("userId") Long userId, @Param("status") String status);
}
