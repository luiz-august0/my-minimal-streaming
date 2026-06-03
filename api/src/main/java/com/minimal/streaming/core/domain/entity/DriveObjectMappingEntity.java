package com.minimal.streaming.core.domain.entity;

import com.minimal.streaming.core.domain.entity.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@ToString(of = "objectKey")
@Entity
@Table(name = "drive_object_mapping")
public class DriveObjectMappingEntity extends BaseEntity {

    @Id
    @Column(name = "object_key", length = 1024)
    private String objectKey;

    @Column(name = "drive_file_id", nullable = false, length = 128)
    private String driveFileId;

    @Column(name = "parent_folder_id", nullable = false, length = 128)
    private String parentFolderId;

    @Column(name = "size_bytes", nullable = false)
    private Long sizeBytes;

    @Column(name = "content_type", length = 128)
    private String contentType;

    public DriveObjectMappingEntity(String objectKey, String driveFileId, String parentFolderId, long sizeBytes, String contentType) {
        this.objectKey = objectKey;
        this.driveFileId = driveFileId;
        this.parentFolderId = parentFolderId;
        this.sizeBytes = sizeBytes;
        this.contentType = contentType;
    }
}
