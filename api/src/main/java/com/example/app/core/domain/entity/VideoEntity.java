package com.example.app.core.domain.entity;

import com.example.app.core.domain.entity.base.BaseEntity;
import com.example.app.core.domain.enums.EnumVideoStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.UUID;

@Getter
@Setter
@ToString(of = "id")
@Entity
@Table(name = "video")
public class VideoEntity extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "status", nullable = false)
    @Convert(converter = EnumVideoStatus.VideoStatusConverter.class)
    private EnumVideoStatus status;

    @Column(name = "error_message")
    private String errorMessage;

    @Column(name = "source_object_key", nullable = false)
    private String sourceObjectKey;

    @Column(name = "dash_manifest_key")
    private String dashManifestKey;

    @Column(name = "hls_manifest_key")
    private String hlsManifestKey;

    @Column(name = "duration_seconds")
    private Integer durationSeconds;
}
