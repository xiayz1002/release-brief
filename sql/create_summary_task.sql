-- 第三阶段第一步：在 release_brief 中执行。
-- 前置：github_release 和 release_summary 已存在。
-- 这里只建表和索引，不会启动后台任务或修改已有摘要。

CREATE TABLE IF NOT EXISTS summary_task (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    repository TEXT NOT NULL,
    external_id BIGINT NOT NULL,
    status TEXT NOT NULL DEFAULT 'PENDING',
    attempt_count INTEGER NOT NULL DEFAULT 0,
    max_attempts INTEGER NOT NULL DEFAULT 3,
    next_run_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_error TEXT,
    summary_id BIGINT,
    started_at TIMESTAMPTZ,
    finished_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_summary_task_release
        FOREIGN KEY (repository, external_id)
        REFERENCES github_release (repository, external_id),

    CONSTRAINT fk_summary_task_result
        FOREIGN KEY (summary_id) REFERENCES release_summary (id),

    CONSTRAINT ck_summary_task_status
        CHECK (status IN ('PENDING', 'RUNNING', 'SUCCEEDED', 'FAILED')),

    CONSTRAINT ck_summary_task_attempts
        CHECK (max_attempts > 0 AND attempt_count BETWEEN 0 AND max_attempts)
);

-- 同一 Release 同时最多有一个等待中或执行中的任务。
-- 终态之后可以新建任务重新生成，保留历史任务记录。
CREATE UNIQUE INDEX IF NOT EXISTS uk_summary_task_active_release
    ON summary_task (repository, external_id)
    WHERE status IN ('PENDING', 'RUNNING');

-- 为后台执行器查找已到执行时间的等待任务准备索引。
CREATE INDEX IF NOT EXISTS idx_summary_task_due
    ON summary_task (next_run_at, id)
    WHERE status = 'PENDING';

-- IF NOT EXISTS 不负责升级同名旧表，后续结构变更另写迁移脚本。
