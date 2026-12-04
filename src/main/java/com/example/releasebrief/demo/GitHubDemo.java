package com.example.releasebrief.demo;

import com.example.releasebrief.client.GitHubReleaseClient;
import com.example.releasebrief.model.Release;
import com.example.releasebrief.repository.ReleaseRepository;
import com.example.releasebrief.support.ReleaseFilter;
import com.example.releasebrief.support.ReleaseParser;

import com.google.gson.JsonParseException;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.format.DateTimeParseException;
import java.util.List;

public class GitHubDemo {

    public static void main(String[] args) {
        if (args.length > 1) {
            System.err.println("只接受一个仓库参数，格式：owner/repo");
            return;
        }

        String repository = args.length == 0
                ? "spring-projects/spring-ai"
                : args[0];

        if (!repository.matches("[A-Za-z0-9-]+/[A-Za-z0-9_.-]+")) {
            System.err.println("仓库格式不正确，请使用 owner/repo");
            return;
        }

        String dbUrl =
                "jdbc:postgresql://localhost:5432/release_brief";
        String dbUsername = "postgres";
        String dbPassword = System.getenv("DB_PASSWORD");

        if (dbPassword == null || dbPassword.isEmpty()) {
            System.err.println("请先设置环境变量 DB_PASSWORD");
            return;
        }

        GitHubReleaseClient client = new GitHubReleaseClient();
        ReleaseRepository releaseRepository = new ReleaseRepository();

        try {
            // 1. 请求 GitHub
            String json = client.fetchReleases(repository);

            // 2. 解析为项目自己的对象
            List<Release> releases =
                    ReleaseParser.parseGitHub(json, repository);

            int inserted = 0;
            int skipped = 0;

            // 3. 建立一次连接，逐条保存
            try (Connection connection = DriverManager.getConnection(
                    dbUrl, dbUsername, dbPassword)) {

                for (Release release : releases) {
                    int affectedRows =
                            releaseRepository.insertRelease(
                                    connection, release);

                    if (affectedRows == 1) {
                        inserted++;
                    } else {
                        skipped++;
                    }
                }
            }

            System.out.println("采集数量：" + releases.size());
            System.out.println("新增数量：" + inserted);
            System.out.println("重复跳过：" + skipped);

            // 4. 入库完成后，筛选正式版本进行展示
            List<Release> stableReleases =
                    ReleaseFilter.onlyStable(releases);

            for (Release release : stableReleases) {
                Main.printRelease(release);
            }

            System.out.println("展示正式版本："
                    + stableReleases.size() + " 条");

        } catch (IOException e) {
            System.err.println("获取 GitHub 数据失败：" + e.getMessage());

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("请求被中断");

        } catch (JsonParseException e) {
            System.err.println("JSON 解析失败：" + e.getMessage());

        } catch (SQLException e) {
            System.err.println("数据库操作失败：" + e.getMessage());

        } catch (DateTimeParseException e) {
            System.err.println("发布时间格式错误：" + e.getMessage());

        } catch (IllegalArgumentException e) {
            System.err.println("数据校验失败：" + e.getMessage());
        }
    }
}