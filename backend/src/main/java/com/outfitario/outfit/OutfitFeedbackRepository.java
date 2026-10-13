package com.outfitario.outfit;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface OutfitFeedbackRepository extends JpaRepository<OutfitFeedback, Long> {

    List<OutfitFeedback> findByUserIdAndTypeInAndCreatedAtAfter(Long userId, Collection<FeedbackType> types, Instant since);
}
