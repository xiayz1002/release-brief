package com.example.releasebrief.service;

import com.example.releasebrief.client.GitHubReleaseClient;
import com.example.releasebrief.model.CollectResult;
import com.example.releasebrief.model.Release;
import com.example.releasebrief.repository.ReleaseRepository;
import com.example.releasebrief.support.ReleaseParser;

import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

@Service
public class ReleaseCollectService {

    private final GitHubReleaseClient gitHubReleaseClient;
    private final ReleaseRepository releaseRepository;
    private final DataSource dataSource;

    public ReleaseCollectService(
            GitHubReleaseClient gitHubReleaseClient,
            ReleaseRepository releaseRepository,
            DataSource dataSource
    ) {
        this.gitHubReleaseClient = gitHubReleaseClient;
        this.releaseRepository = releaseRepository;
        this.dataSource = dataSource;
    }

    public CollectResult collectReleases(String repository)
            throws IOException, InterruptedException, SQLException {

        // 1. 请求 GitHub，拿到 JSON
        String json =
                gitHubReleaseClient.fetchReleases(repository);

        // 2. 解析成内部对象
        List<Release> releases =
                ReleaseParser.parseGitHub(json, repository);

        // 3. 获取连接，逐条保存
        int inserted = 0;

        try (Connection connection = dataSource.getConnection()) {
            for (Release release : releases) {
                inserted += releaseRepository.insertRelease(
                        connection,
                        release
                );
            }
        }

        // 4. 返回本次采集统计
        int fetched = releases.size();
        int skipped = fetched - inserted;

        return new CollectResult(repository, fetched, inserted, skipped);
    }
}