-- 在项目数据库 release_brief 中执行。
-- 仅用于初始化，不负责修改已有表结构。

CREATE TABLE IF NOT EXISTS github_release (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    repository TEXT NOT NULL,
    external_id BIGINT NOT NULL,
    version TEXT NOT NULL,
    description TEXT,
    prerelease BOOLEAN NOT NULL,
    html_url TEXT,
    published_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uk_release_repository_external
    UNIQUE (repository, external_id)
    );