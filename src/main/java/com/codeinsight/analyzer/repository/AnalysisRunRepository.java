package com.codeinsight.analyzer.repository;

import com.codeinsight.analyzer.domain.AnalysisRunEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

public interface AnalysisRunRepository extends JpaRepository<AnalysisRunEntity, String> {
    List<AnalysisRunEntity> findAllByOrderByUpdatedAtDesc(Pageable pageable);

    @Query("select r.id from AnalysisRunEntity r where r.updatedAt < :cutoff order by r.updatedAt asc")
    List<String> findIdsOlderThan(Instant cutoff, Pageable pageable);
}
