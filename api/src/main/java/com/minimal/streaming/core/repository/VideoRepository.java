package com.minimal.streaming.core.repository;

import com.minimal.streaming.core.domain.entity.VideoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface VideoRepository extends JpaRepository<VideoEntity, UUID> {
}
