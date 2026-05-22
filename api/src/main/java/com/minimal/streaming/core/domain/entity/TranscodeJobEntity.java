package com.minimal.streaming.core.domain.entity;

import com.minimal.streaming.core.domain.entity.base.BaseEntity;
import com.minimal.streaming.core.domain.enums.EnumJobStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;
import java.util.UUID;

@Getter
@Setter
@ToString(of = "id")
@Entity
@Table(name = "transcode_job")
public class TranscodeJobEntity extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "video_id", nullable = false, unique = true)
    private UUID videoId;

    @Column(name = "status", nullable = false)
    @Convert(converter = EnumJobStatus.JobStatusConverter.class)
    private EnumJobStatus status;

    @Column(name = "attempts", nullable = false)
    private int attempts = 0;

    @Column(name = "error_message")
    private String errorMessage;

    @Column(name = "started_at")
    @Temporal(TemporalType.TIMESTAMP)
    private Date startedAt;

    @Column(name = "finished_at")
    @Temporal(TemporalType.TIMESTAMP)
    private Date finishedAt;
}
