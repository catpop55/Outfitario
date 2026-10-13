package com.outfitario.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PatternRepository extends JpaRepository<Pattern, Long> {

    Optional<Pattern> findByCode(String code);

    List<Pattern> findAllByOrderByBoldnessAscCodeAsc();
}
