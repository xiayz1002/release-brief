package com.example.releasebrief.service;

import com.example.releasebrief.client.DeepSeekClient;
import com.example.releasebrief.model.Release;
import com.example.releasebrief.model.ReleaseSummary;
import com.example.releasebrief.repository.ReleaseRepository;
import com.example.releasebrief.repository.SummaryRepository;

import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.NoSuchElementException;
import java.util.Optional;

@Service
public class SummaryService {

    private final DataSource dataSource;
    private final ReleaseRepository releaseRepository;
    private final SummaryRepository summaryRepository;
    private final DeepSeekClient deepSeekClient;

    public SummaryService(
            DataSource dataSource,
            ReleaseRepository releaseRepository,
            SummaryRepository summaryRepository,
            DeepSeekClient deepSeekClient
    ) {
        this.dataSource = dataSource;
        this.releaseRepository = releaseRepository;
        this.summaryRepository = summaryRepository;
        this.deepSeekClient = deepSeekClient;
    }

    public ReleaseSummary generateAndSaveSummary(
            String repository,
            long externalId
    ) throws SQLException, IOException, InterruptedException {
        validateReleaseKey(repository, externalId);

        // 1. 精确读取原文。离开 try 时立即归还查询连接。
        Release release;
        try (Connection connection = dataSource.getConnection()) {
            release = releaseRepository.findByRepositoryAndExternalId(
                    connection, repository, externalId
            ).orElseThrow(() -> new NoSuchElementException(
                    "未找到 Release：" + repository + "，externalId=" + externalId
            ));
        }

        // 2. 等待模型时不占用数据库连接；失败则不会进入保存步骤。
        String summary = deepSeekClient.generateSummary(release);

        // 3. 重新借连接，单条 UPSERT 自动提交，保留真实摘要。
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(true);
            return summaryRepository.saveSummary(
                    connection,
                    repository,
                    externalId,
                    summary,
                    deepSeekClient.getModelName()
            );
        }
    }

    // 只读取已保存的摘要，不调用模型。查不到返回 Optional.empty()。
    public Optional<ReleaseSummary> findSummary(
            String repository,
            long externalId
    ) throws SQLException {
        validateReleaseKey(repository, externalId);

        try (Connection connection = dataSource.getConnection()) {
            return summaryRepository.findByRepositoryAndExternalId(
                    connection, repository, externalId
            );
        }
    }

    private static void validateReleaseKey(String repository, long externalId) {
        if (repository == null
                || !repository.matches("[A-Za-z0-9-]+/[A-Za-z0-9_.-]+")) {
            throw new IllegalArgumentException("仓库格式不正确，请使用 owner/repo");
        }
        if (externalId <= 0) {
            throw new IllegalArgumentException("externalId 必须为正整数");
        }
    }
}
