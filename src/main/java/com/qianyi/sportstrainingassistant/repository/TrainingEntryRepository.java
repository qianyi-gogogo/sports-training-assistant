package com.qianyi.sportstrainingassistant.repository;

import com.qianyi.sportstrainingassistant.entity.TrainingEntryEntity;
import com.qianyi.sportstrainingassistant.entity.TrainingEntryEntity.Kind;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import java.time.LocalDate;
import java.util.List;

public interface TrainingEntryRepository extends JpaRepository<TrainingEntryEntity, Long> {
    List<TrainingEntryEntity> findByUserIdAndKindOrderByEntryDateDescIdDesc(Long userId, Kind kind, Pageable pageable);
    List<TrainingEntryEntity> findByUserIdAndKindAndEntryDateGreaterThanEqualOrderByEntryDateDescIdDesc(Long userId, Kind kind, LocalDate date, Pageable pageable);
    long countByUserIdAndKind(Long userId, Kind kind);
}
