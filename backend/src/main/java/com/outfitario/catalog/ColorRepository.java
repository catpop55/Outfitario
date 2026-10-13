package com.outfitario.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ColorRepository extends JpaRepository<Color, Long> {

    Optional<Color> findByCode(String code);

    List<Color> findAllByOrderBySortOrder();
}
