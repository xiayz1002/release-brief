package com.example.releasebrief.repository;

import com.example.releasebrief.model.SummaryTask;
import com.example.releasebrief.model.SummaryTaskStatus;

import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Optional;

@Repository
public class SummaryTaskRepository {

    // Connection 由调用方管理，本类不提交、回滚或关闭连接。
    public Optional<SummaryTask> findById(
            Connection connection,
            long id
    ) throws SQLException {
        if (id <= 0) {
            throw new IllegalArgumentException("任务 ID 必须为正整数");
        }

        String sql = """
                SELECT id, repository, external_id, status,
                       attempt_count, max_attempts, next_run_at,
                       last_error, summary_id, started_at, finished_at,
                       created_at, updated_at
                FROM summary_task
                WHERE id = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }

                return Optional.of(mapRow(resultSet));
            }
        }
    }

    // 新任务的状态、执行次数和时间由数据库默认值提供。
    // 已有 PENDING/RUNNING 任务时不插入，返回 Optional.empty()。
    public Optional<SummaryTask> createPending(
            Connection connection,
            String repository,
            long externalId
    ) throws SQLException {
        validateReleaseKey(repository, externalId);

        String sql = """
                INSERT INTO summary_task (repository, external_id)
                VALUES (?, ?)
                ON CONFLICT (repository, external_id)
                    WHERE status IN ('PENDING', 'RUNNING')
                DO NOTHING
                RETURNING id, repository, external_id, status,
                          attempt_count, max_attempts, next_run_at,
                          last_error, summary_id, started_at, finished_at,
                          created_at, updated_at
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, repository);
            statement.setLong(2, externalId);

            // INSERT 带 RETURNING，因此用 executeQuery 读取新记录。
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }

                return Optional.of(mapRow(resultSet));
            }
        }
    }

    // 部分唯一索引保证同一 Release 最多只有一条活动任务。
    // 与 createPending 分开执行时，期间任务可能已结束；调用方需处理空结果。
    public Optional<SummaryTask> findActiveByRelease(
            Connection connection,
            String repository,
            long externalId
    ) throws SQLException {
        validateReleaseKey(repository, externalId);

        String sql = """
                SELECT id, repository, external_id, status,
                       attempt_count, max_attempts, next_run_at,
                       last_error, summary_id, started_at, finished_at,
                       created_at, updated_at
                FROM summary_task
                WHERE repository = ?
                  AND external_id = ?
                  AND status IN ('PENDING', 'RUNNING')
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, repository);
            statement.setLong(2, externalId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }

                return Optional.of(mapRow(resultSet));
            }
        }
    }

    private static SummaryTask mapRow(ResultSet resultSet)
            throws SQLException {
        return new SummaryTask(
                resultSet.getLong("id"),
                resultSet.getString("repository"),
                resultSet.getLong("external_id"),
                SummaryTaskStatus.valueOf(resultSet.getString("status")),
                resultSet.getInt("attempt_count"),
                resultSet.getInt("max_attempts"),
                readTime(resultSet, "next_run_at"),
                resultSet.getString("last_error"),
                resultSet.getObject("summary_id", Long.class),
                readTime(resultSet, "started_at"),
                readTime(resultSet, "finished_at"),
                readTime(resultSet, "created_at"),
                readTime(resultSet, "updated_at")
        );
    }

    // 统一转换为 UTC 时间字符串，并保留尚未开始、结束时的 null。
    private static String readTime(ResultSet resultSet, String column)
            throws SQLException {
        OffsetDateTime time = resultSet.getObject(column, OffsetDateTime.class);
        return time == null ? null : time.toInstant().toString();
    }

    private static void validateReleaseKey(String repository, long externalId) {
        if (repository == null || repository.isBlank()) {
            throw new IllegalArgumentException("仓库名不能为空");
        }
        if (externalId <= 0) {
            throw new IllegalArgumentException("externalId 必须为正整数");
        }
    }
}
