package com.example.releasebrief.service;

import com.example.releasebrief.model.Release;
import com.example.releasebrief.repository.ReleaseRepository;
import com.example.releasebrief.support.ReleaseFilter;

import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

@Service
public class ReleaseService {

    private final DataSource dataSource;
    private final ReleaseRepository releaseRepository;

    public ReleaseService(
            DataSource dataSource,
            ReleaseRepository releaseRepository
    ) {
        this.dataSource = dataSource;
        this.releaseRepository = releaseRepository;
    }

    public List<Release> findStableReleases(String repository)
            throws SQLException {

        try (Connection connection = dataSource.getConnection()) {

            List<Release> releases =
                    releaseRepository.findByRepository(
                            connection,
                            repository
                    );

            return ReleaseFilter.onlyStable(releases);
        }
    }
}