package com.example.releasebrief.demo;

import com.example.releasebrief.client.DeepSeekClient;
import com.example.releasebrief.model.Release;
import com.example.releasebrief.repository.ReleaseRepository;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DeepSeekDemo {

    public static void main(String[] args)
            throws SQLException, IOException, InterruptedException {

        // 1. 读取程序参数
        if (args.length != 2) {
            throw new IllegalArgumentException(
                    "请提供两个程序参数：仓库名 externalId"
            );
        }

        String repository = args[0];
        long externalId = Long.parseLong(args[1]);

        if (!repository.matches("[A-Za-z0-9-]+/[A-Za-z0-9_.-]+")) {
            throw new IllegalArgumentException(
                    "仓库格式不正确，请使用 owner/repo"
            );
        }

        String dbPassword = requireEnv("DB_PASSWORD");

        // 2. 从数据库读取一个 Release
        ReleaseRepository releaseRepository =
                new ReleaseRepository();

        Release release;

        try (Connection connection = DriverManager.getConnection(
                "jdbc:postgresql://localhost:5432/release_brief",
                "postgres",
                dbPassword
        )) {
            release = releaseRepository.findByRepositoryAndExternalId(
                    connection,
                    repository,
                    externalId
            ).orElseThrow(() -> new IllegalArgumentException(
                    "数据库中没有这个 Release，请检查仓库名和 externalId"
            ));
        }

        System.out.println("仓库：" + release.getRepository());
        System.out.println("版本：" + release.getVersion());
        System.out.println("来源：" + release.getHtmlUrl());

        // 3. 调用模型客户端，展示摘要
        DeepSeekClient deepSeekClient = new DeepSeekClient();
        String summary = deepSeekClient.generateSummary(release);

        System.out.println("中文摘要：");
        System.out.println(summary);
    }

    // 读取必要的环境变量，不打印变量的值
    private static String requireEnv(String name) {
        String value = System.getenv(name);

        if (value == null || value.isEmpty()) {
            throw new IllegalStateException(
                    "请在 DeepSeekDemo 运行配置中设置 " + name
            );
        }

        return value;
    }
}