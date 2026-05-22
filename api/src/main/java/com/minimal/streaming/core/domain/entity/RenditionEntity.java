package com.minimal.streaming.core.domain.entity;

import com.minimal.streaming.core.domain.entity.base.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.UUID;

@Getter
@Setter
@ToString(of = "id")
@Entity
@Table(name = "rendition")
public class RenditionEntity extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "video_id", nullable = false)
    private UUID videoId;

    @Column(name = "label", nullable = false)
    private String label;

    @Column(name = "width", nullable = false)
    private int width;

    @Column(name = "height", nullable = false)
    private int height;

    @Column(name = "video_bitrate_kbps", nullable = false)
    private int videoBitrateKbps;

    @Column(name = "video_codec", nullable = false)
    private String videoCodec;

    @Column(name = "audio_codec", nullable = false)
    private String audioCodec;

    @Column(name = "segment_base_key", nullable = false)
    private String segmentBaseKey;
}
