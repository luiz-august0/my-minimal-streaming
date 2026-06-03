package com.minimal.streaming.core.repository;

import com.minimal.streaming.core.domain.entity.DriveObjectMappingEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface DriveObjectMappingRepository extends JpaRepository<DriveObjectMappingEntity, String> {

    default Optional<DriveObjectMappingEntity> findByObjectKey(String key) {
        return findById(key);
    }

    default boolean existsByObjectKey(String key) {
        return existsById(key);
    }

    @Modifying
    @Query("UPDATE DriveObjectMappingEntity d SET d.driveFileId = :driveFileId WHERE d.objectKey = :objectKey")
    void updateDriveFileId(@Param("objectKey") String objectKey, @Param("driveFileId") String driveFileId);
}
