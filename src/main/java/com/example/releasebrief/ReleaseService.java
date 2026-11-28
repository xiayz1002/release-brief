package com.example.releasebrief;

import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

@Service
public class ReleaseService {

    private final DataSource dataSource;

    private final ReleaseRepository releaseRepository =
            new ReleaseRepository();

    public ReleaseService(DataSource dataSource) {
        this.dataSource = dataSource;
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