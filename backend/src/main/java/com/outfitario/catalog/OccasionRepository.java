package com.outfitario.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OccasionRepository extends JpaRepository<Occasion, Long> {

    Optional<Occasion> findByCode(String code);

    List<Occasion> findAllByOrderBySortOrder();
}
