package com.example.app.core.repository;

import com.example.app.core.domain.entity.RenditionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RenditionRepository extends JpaRepository<RenditionEntity, UUID> {

    List<RenditionEntity> findByVideoId(UUID videoId);
}
