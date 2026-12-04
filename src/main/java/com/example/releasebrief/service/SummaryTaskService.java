package com.example.releasebrief.service;

import com.example.releasebrief.model.SummaryTask;
import com.example.releasebrief.repository.ReleaseRepository;
import com.example.releasebrief.repository.SummaryTaskRepository;

import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.NoSuchElementException;
import java.util.Optional;

@Service
public class SummaryTaskService {

    // 处理提交时的并发竞争次数，与任务的模型执行次数 max_attempts 无关。
    private static final int MAX_SUBMISSION_ATTEMPTS = 3;

    private final DataSource dataSource;
    private final ReleaseRepository releaseRepository;
    private final SummaryTaskRepository summaryTaskRepository;

    public SummaryTaskService(
            DataSource dataSource,
            ReleaseRepository releaseRepository,
            SummaryTaskRepository summaryTaskRepository
    ) {
        this.dataSource = dataSource;
        this.releaseRepository = releaseRepository;
        this.summaryTaskRepository = summaryTaskRepository;
    }

    public SummaryTask submitTask(String repository, long externalId)
            throws SQLException {
        validateReleaseKey(repository, externalId);

        try (Connection connection = dataSource.getConnection()) {
            // 新任务在返回给调用方前已提交；后续查询使用新的事务快照。
            connection.setAutoCommit(true);

            releaseRepository.findByRepositoryAndExternalId(
                    connection, repository, externalId
            ).orElseThrow(() -> new NoSuchElementException(
                    "未找到 Release：" + repository + "，externalId=" + externalId
            ));

            for (int attempt = 0; attempt < MAX_SUBMISSION_ATTEMPTS; attempt++) {
                Optional<SummaryTask> created = summaryTaskRepository.createPending(
                        connection, repository, externalId
                );
                if (created.isPresent()) {
                    return created.get();
                }

                Optional<SummaryTask> active = summaryTaskRepository.findActiveByRelease(
                        connection, repository, externalId
                );
                if (active.isPresent()) {
                    return active.get();
                }

                // 冲突任务可能已进入终态，再尝试创建；始终由唯一索引防重复。
            }

            throw new IllegalStateException("任务提交竞争较多，请稍后重试");
        }
    }

    public Optional<SummaryTask> findTask(long id) throws SQLException {
        if (id <= 0) {
            throw new IllegalArgumentException("任务 ID 必须为正整数");
        }

        try (Connection connection = dataSource.getConnection()) {
            return summaryTaskRepository.findById(connection, id);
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
