package com.codeinsight.analyzer.repository;

import com.codeinsight.analyzer.domain.RepoCacheEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface RepoCacheRepository extends JpaRepository<RepoCacheEntry, UUID> {

    @Query("select coalesce(sum(r.sizeBytes), 0) from RepoCacheEntry r")
    long totalSizeBytes();

    List<RepoCacheEntry> findAllByOrderByLastAccessedAtAsc();
}
