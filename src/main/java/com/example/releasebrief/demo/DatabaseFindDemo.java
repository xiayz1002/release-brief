package com.example.releasebrief.demo;

import com.example.releasebrief.model.Release;
import com.example.releasebrief.repository.ReleaseRepository;
import com.example.releasebrief.support.ReleaseFilter;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;

public class DatabaseFindDemo {

    public static void main(String[] args) {
        if (args.length > 1) {
            System.err.println("只接受一个仓库参数，格式：owner/repo");
            return;
        }

        String repository = args.length == 0
                ? "demo/release-brief"
                : args[0];

        String url = "jdbc:postgresql://localhost:5432/release_brief";
        String username = "postgres";
        String password = System.getenv("DB_PASSWORD");

        if (password == null || password.isEmpty()) {
            System.err.println("请先设置环境变量 DB_PASSWORD");
            return;
        }

        ReleaseRepository releaseRepository = new ReleaseRepository();

        try (Connection connection =
                     DriverManager.getConnection(url, username, password)) {

            // 从数据库读取，而不是请求 GitHub
            List<Release> releases =
                    releaseRepository.findByRepository(
                            connection,
                            repository
                    );

            List<Release> stableReleases =
                    ReleaseFilter.onlyStable(releases);

            System.out.println("查询仓库：" + repository);

            for (Release release : stableReleases) {
                Main.printRelease(release);
            }

            System.out.println("数据库中查到 "
                    + releases.size() + " 条记录");

            System.out.println("其中正式版本 "
                    + stableReleases.size() + " 条");

        } catch (SQLException e) {
            System.err.println("数据库查询失败：" + e.getMessage());
        }
    }
}