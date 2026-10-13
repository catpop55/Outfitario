package com.outfitario.catalog;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EssentialItemRepository extends JpaRepository<EssentialItem, Long> {

    @EntityGraph(attributePaths = {"category", "color", "pattern", "style"})
    List<EssentialItem> findByActiveTrue();

    Optional<EssentialItem> findByCode(String code);
}
