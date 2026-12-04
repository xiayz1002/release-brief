package com.example.releasebrief.demo;

import com.example.releasebrief.model.Release;
import com.example.releasebrief.model.ReleaseSummary;
import com.example.releasebrief.repository.ReleaseRepository;
import com.example.releasebrief.repository.SummaryRepository;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class SummaryDatabaseDemo {

    public static void main(String[] args) throws SQLException {
        if (args.length != 2) {
            throw new IllegalArgumentException(
                    "请提供两个程序参数：仓库名 externalId"
            );
        }

        String repository = args[0];
        long externalId = Long.parseLong(args[1]);
        String password = System.getenv("DB_PASSWORD");

        if (password == null || password.isEmpty()) {
            throw new IllegalStateException(
                    "请在 SummaryDatabaseDemo 运行配置中设置 DB_PASSWORD"
            );
        }

        ReleaseRepository releaseRepository = new ReleaseRepository();
        SummaryRepository summaryRepository = new SummaryRepository();

        try (Connection connection = DriverManager.getConnection(
                "jdbc:postgresql://localhost:5432/release_brief",
                "postgres",
                password
        )) {
            // 仅用于回滚验收；正式保存的事务边界由调用方另行决定。
            connection.setAutoCommit(false);

            try {
                Release release = releaseRepository
                        .findByRepositoryAndExternalId(
                                connection, repository, externalId
                        )
                        .orElseThrow(() -> new IllegalArgumentException(
                                "没有对应的 Release，请检查仓库名和 externalId"
                        ));

                ReleaseSummary first = summaryRepository.saveSummary(
                        connection,
                        repository,
                        externalId,
                        "【模拟摘要】第一次保存，用于验证 JDBC，不是模型生成内容。",
                        "mock"
                );

                ReleaseSummary updated = summaryRepository.saveSummary(
                        connection,
                        repository,
                        externalId,
                        "【模拟摘要】第二次保存，验证同一版本更新已有摘要。",
                        "mock-updated"
                );

                ReleaseSummary found = summaryRepository
                        .findByRepositoryAndExternalId(
                                connection, repository, externalId
                        )
                        .orElseThrow(() -> new IllegalStateException(
                                "保存后未查到摘要"
                        ));

                if (first.id() != updated.id()
                        || !first.createdAt().equals(updated.createdAt())
                        || !updated.equals(found)) {
                    throw new IllegalStateException(
                            "验收失败：更新或查询结果不符合预期"
                    );
                }

                System.out.println("版本：" + release.getVersion());
                System.out.println("首次保存 id：" + first.id());
                System.out.println("再次保存 id：" + updated.id());
                System.out.println("创建时间保持不变：true");
                System.out.println("查询结果与保存结果一致：true");
                System.out.println("查询摘要：" + found.summary());
                System.out.println("模型标识：" + found.model());
                System.out.println("来源：" + release.getHtmlUrl());
            } finally {
                connection.rollback();
            }

            System.out.println("验收操作已回滚，不保留模拟摘要；已有摘要恢复原状。");
        }
    }
}
