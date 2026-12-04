package com.example.releasebrief.demo;

import com.example.releasebrief.model.Release;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;

public class DatabaseInsertDemo {

    public static void main(String[] args) {
        String url = "jdbc:postgresql://localhost:5432/release_brief";
        String username = "postgres";
        String password = System.getenv("DB_PASSWORD");

        if (password == null || password.isEmpty()) {
            System.err.println("请先设置环境变量 DB_PASSWORD");
            return;
        }

        // 模拟数据，不是 GitHub 的真实版本
        Release release = new Release(
                "demo/release-brief",
                "v1.1.0",
                "通过 Java 插入的模拟版本",
                false,
                10002L,
                null,
                null
        );

        try (Connection connection =
                     DriverManager.getConnection(url, username, password)) {

            int affectedRows = insertRelease(connection, release);

            if (affectedRows == 1) {
                System.out.println("新增成功：" + release.getVersion());
            } else {
                System.out.println("记录已存在，跳过插入："
                        + release.getVersion());
            }

        } catch (SQLException e) {
            System.err.println("数据库操作失败：" + e.getMessage());
        }
    }

    private static int insertRelease(
            Connection connection,
            Release release
    ) throws SQLException {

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
}