package com.example.releasebrief.repository;

import com.example.releasebrief.model.ReleaseSummary;

import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Optional;

@Repository
public class SummaryRepository {

    // 首次保存时插入，再次保存同一版本时更新；返回保存后的记录。
    // Connection 由调用方管理，本方法不提交、回滚或关闭连接。
    public ReleaseSummary saveSummary(
            Connection connection,
            String repository,
            long externalId,
            String summary,
            String model
    ) throws SQLException {
        requireText(repository, "仓库名");
        requireText(summary, "摘要");
        requireText(model, "模型名称");

        String sql = """
                INSERT INTO release_summary (
                    repository, external_id, summary, model
                )
                VALUES (?, ?, ?, ?)
                ON CONFLICT (repository, external_id) DO UPDATE
                SET summary = EXCLUDED.summary,
                    model = EXCLUDED.model,
                    updated_at = CURRENT_TIMESTAMP
                RETURNING id, repository, external_id, summary, model,
                          created_at, updated_at
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, repository);
            statement.setLong(2, externalId);
            statement.setString(3, summary);
            statement.setString(4, model);

            // INSERT 带 RETURNING，返回结果集，因此使用 executeQuery。
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    throw new SQLException("保存摘要失败：数据库没有返回记录");
                }

                return mapRow(resultSet);
            }
        }
    }

    public Optional<ReleaseSummary> findByRepositoryAndExternalId(
            Connection connection,
            String repository,
            long externalId
    ) throws SQLException {
        requireText(repository, "仓库名");

        String sql = """
                SELECT id, repository, external_id, summary, model,
                       created_at, updated_at
                FROM release_summary
                WHERE repository = ?
                  AND external_id = ?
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

    private static ReleaseSummary mapRow(ResultSet resultSet)
            throws SQLException {
        OffsetDateTime createdAt = resultSet.getObject(
                "created_at", OffsetDateTime.class
        );
        OffsetDateTime updatedAt = resultSet.getObject(
                "updated_at", OffsetDateTime.class
        );

        return new ReleaseSummary(
                resultSet.getLong("id"),
                resultSet.getString("repository"),
                resultSet.getLong("external_id"),
                resultSet.getString("summary"),
                resultSet.getString("model"),
                createdAt.toInstant().toString(),
                updatedAt.toInstant().toString()
        );
    }

    private static void requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + "不能为空");
        }
    }
}
