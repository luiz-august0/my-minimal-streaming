create table if not exists video (
                                     id              uuid        not null,
                                     title           varchar     not null,
                                     status          varchar     not null,
                                     error_message   text,
                                     source_object_key varchar   not null,
                                     dash_manifest_key varchar,
                                     hls_manifest_key  varchar,
                                     duration_seconds  int,
                                     created_at      timestamp,
                                     updated_at      timestamp,
                                     constraint video_pk primary key (id)
    );

create table if not exists transcode_job (
                                             id              uuid        not null,
                                             video_id        uuid        not null,
                                             status          varchar     not null,
                                             attempts        int         not null default 0,
                                             error_message   text,
                                             started_at      timestamp,
                                             finished_at     timestamp,
                                             created_at      timestamp,
                                             updated_at      timestamp,
                                             constraint transcode_job_pk         primary key (id),
    constraint transcode_job_video_un   unique (video_id),
    constraint transcode_job_video_fk   foreign key (video_id) references video(id)
    );

create table if not exists rendition (
                                         id                  uuid    not null,
                                         video_id            uuid    not null,
                                         label               varchar not null,
                                         width               int     not null,
                                         height              int     not null,
                                         video_bitrate_kbps  int     not null,
                                         video_codec         varchar not null,
                                         audio_codec         varchar not null,
                                         segment_base_key    varchar not null,
                                         created_at          timestamp,
                                         updated_at          timestamp,
                                         constraint rendition_pk         primary key (id),
    constraint rendition_video_fk   foreign key (video_id) references video(id)
    );

create index if not exists idx_transcode_job_status    on transcode_job(status);
create index if not exists idx_transcode_job_video_id  on transcode_job(video_id);
create index if not exists idx_rendition_video_id      on rendition(video_id);
