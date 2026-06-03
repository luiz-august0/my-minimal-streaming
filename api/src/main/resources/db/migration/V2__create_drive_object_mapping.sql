create table if not exists drive_object_mapping (
    object_key       varchar(1024) not null,
    drive_file_id    varchar(128)  not null,
    parent_folder_id varchar(128)  not null,
    size_bytes       bigint        not null,
    content_type     varchar(128),
    created_at       timestamp,
    updated_at       timestamp,
    constraint drive_object_mapping_pk primary key (object_key)
);

create index if not exists idx_drive_object_mapping_parent on drive_object_mapping(parent_folder_id);
