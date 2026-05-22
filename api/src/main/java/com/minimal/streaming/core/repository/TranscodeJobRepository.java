package com.minimal.streaming.core.repository;

import com.minimal.streaming.core.domain.entity.TranscodeJobEntity;
import com.minimal.streaming.core.domain.enums.EnumJobStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TranscodeJobRepository extends JpaRepository<TranscodeJobEntity, UUID> {

    List<TranscodeJobEntity> findByStatus(EnumJobStatus status);

    Optional<TranscodeJobEntity> findByVideoId(UUID videoId);

    @Query("select j from TranscodeJobEntity j where j.status = 'PROCESSING' and j.finishedAt is null")
    List<TranscodeJobEntity> findOrphanProcessing();
}
