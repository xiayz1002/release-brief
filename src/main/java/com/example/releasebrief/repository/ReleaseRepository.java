package com.example.releasebrief.repository;

import com.example.releasebrief.model.Release;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Repository;
import java.util.Optional;


@Repository
public class ReleaseRepository {

    public int insertRelease(Connection connection, Release release)
            throws SQLException {

        if (release.getRepository() == null
                || release.getRepository().isBlank()
                || release.getExternalId() == null
                || release.getVersion() == null
                || release.getVersion().isBlank()) {

            throw new IllegalArgumentException(
                    "入库失败：仓库名、外部 ID、版本标签不能为空");
        }

        String sql = """
                INSERT INTO github_release (
                    repository,
                    external_id,
                    version,
                    description,
                    prerelease,
                    html_url,
                    published_at
                )
                VALUES (?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (repository, external_id) DO NOTHING
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, release.getRepository());
            statement.setLong(2, release.getExternalId());
            statement.setString(3, release.getVersion());
            statement.setString(4, release.getDescription());
            statement.setBoolean(5, release.isPrerelease());
            statement.setString(6, release.getHtmlUrl());

            if (release.getPublishedAt() == null) {
                statement.setNull(7, Types.TIMESTAMP_WITH_TIMEZONE);
            } else {
                OffsetDateTime publishedAt =
                        OffsetDateTime.parse(release.getPublishedAt());

                statement.setObject(7, publishedAt);
            }

            return statement.executeUpdate();
        }
    }
    // 根据仓库名和 GitHub Release ID，精确查询一个版本
    public Optional<Release> findByRepositoryAndExternalId(
            Connection connection,
            String repository,
            long externalId
    ) throws SQLException {

        String sql = """
            SELECT repository, external_id, version, description,
                   prerelease, html_url, published_at
            FROM github_release
            WHERE repository = ?
              AND external_id = ?
            """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, repository);
            statement.setLong(2, externalId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (!resultSet.next()) {
                    return Optional.empty();
                }

                OffsetDateTime publishedAt = resultSet.getObject(
                        "published_at",
                        OffsetDateTime.class
                );

                Release release = new Release(
                        resultSet.getString("repository"),
                        resultSet.getString("version"),
                        resultSet.getString("description"),
                        resultSet.getBoolean("prerelease"),
                        resultSet.getLong("external_id"),
                        resultSet.getString("html_url"),
                        publishedAt == null
                                ? null
                                : publishedAt.toInstant().toString()
                );

                return Optional.of(release);
            }
        }
    }

    // 查询一个仓库的全部版本，没有记录时返回空列表
    public List<Release> findByRepository(
            Connection connection,
            String repository
    ) throws SQLException {

        String sql = """
                SELECT repository, external_id, version, description,
                       prerelease, html_url, published_at
                FROM github_release
                WHERE repository = ?
                ORDER BY published_at DESC NULLS LAST, id DESC
                """;

        List<Release> releases = new ArrayList<>();

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, repository);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    OffsetDateTime publishedAt = resultSet.getObject(
                            "published_at",
                            OffsetDateTime.class
                    );

                    Release release = new Release(
                            resultSet.getString("repository"),
                            resultSet.getString("version"),
                            resultSet.getString("description"),
                            resultSet.getBoolean("prerelease"),
                            resultSet.getLong("external_id"),
                            resultSet.getString("html_url"),
                            publishedAt == null
                                    ? null
                                    : publishedAt.toInstant().toString()
                    );

                    releases.add(release);
                }
            }
        }

        return releases;
    }
}