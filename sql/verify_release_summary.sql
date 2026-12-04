-- 手动验收：已有 Release 至少一条，摘要表已创建。
-- 建议在一个没有其他未提交操作的 psql 会话中单独执行。
-- 两次 RETURNING 应指向同一 id，created_at 保持不变，第二次内容更新。
-- 最后 ROLLBACK：撤销本脚本的摘要写入，保留原来的数据。
-- identity 序列编号可能前进，这是 PostgreSQL 正常行为，不保证连续。

BEGIN;

-- 1. 选择最早入库的一条 Release，保存明确标记的模拟摘要。
INSERT INTO release_summary (
    repository, external_id, summary, model
)
SELECT repository,
       external_id,
       '【模拟摘要】用于验证摘要保存，不是模型生成内容。',
       'mock'
FROM github_release
ORDER BY id
LIMIT 1
ON CONFLICT (repository, external_id) DO UPDATE
SET summary = EXCLUDED.summary,
    model = EXCLUDED.model,
    updated_at = CURRENT_TIMESTAMP
RETURNING id, repository, external_id, summary, model, created_at, updated_at;

-- 2. 再次保存同一版本：更新内容，不新增另一条摘要。
INSERT INTO release_summary (
    repository, external_id, summary, model
)
SELECT repository,
       external_id,
       '【模拟摘要】这是更新后的内容，用于验证同一版本只保留一份摘要。',
       'mock-updated'
FROM github_release
ORDER BY id
LIMIT 1
ON CONFLICT (repository, external_id) DO UPDATE
SET summary = EXCLUDED.summary,
    model = EXCLUDED.model,
    updated_at = CURRENT_TIMESTAMP
RETURNING id, repository, external_id, summary, model, created_at, updated_at;

-- 3. 查询这一版本的摘要及来源。预期一行，内容为第二次写入的模拟摘要。
SELECT s.id,
       s.repository,
       s.external_id,
       r.version,
       s.summary,
       s.model,
       r.html_url,
       s.created_at,
       s.updated_at
FROM release_summary s
JOIN github_release r
  ON r.repository = s.repository
 AND r.external_id = s.external_id
WHERE (s.repository, s.external_id) = (
    SELECT repository, external_id
    FROM github_release
    ORDER BY id
    LIMIT 1
);

ROLLBACK;
