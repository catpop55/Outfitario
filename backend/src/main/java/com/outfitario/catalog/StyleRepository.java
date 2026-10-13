package com.outfitario.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface StyleRepository extends JpaRepository<Style, Long> {

    List<Style> findByCodeIn(Collection<String> codes);

    List<Style> findAllByOrderBySortOrder();
}
