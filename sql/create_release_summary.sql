-- 在 release_brief 数据库中执行，前提是 github_release 表已创建。
-- 只初始化新表；IF NOT EXISTS 不会修正同名旧表的结构。

CREATE TABLE IF NOT EXISTS release_summary (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    repository TEXT NOT NULL,
    external_id BIGINT NOT NULL,
    summary TEXT NOT NULL,
    model TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uk_summary_repository_external
        UNIQUE (repository, external_id),

    CONSTRAINT fk_summary_release
        FOREIGN KEY (repository, external_id)
        REFERENCES github_release (repository, external_id),

    CONSTRAINT ck_summary_not_blank
        CHECK (btrim(summary) <> ''),

    CONSTRAINT ck_summary_model_not_blank
        CHECK (btrim(model) <> '')
);
