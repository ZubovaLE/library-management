package com.zubova.library.bookloan.report;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Repository
@RequiredArgsConstructor
public class OverdueReaderReportRepository {

    private static final String QUERY = """
            SELECT r.id AS reader_id,
                   r.first_name,
                   r.last_name,
                   COUNT(*) AS overdue_count,
                   MIN(l.due_date) AS oldest_due_date
            FROM book_loans l
            JOIN readers r ON l.reader_id = r.id
            WHERE l.status = 'ACTIVE'
              AND l.due_date < ?
            GROUP BY r.id, r.first_name, r.last_name
            ORDER BY overdue_count DESC, oldest_due_date ASC, reader_id ASC
            LIMIT ? OFFSET ?
            """;

    private static final String COUNT_QUERY = """
            SELECT COUNT(DISTINCT l.reader_id)
            FROM book_loans l
            WHERE l.status = 'ACTIVE'
              AND l.due_date < ?
            """;

    private static final RowMapper<OverdueReaderReportDto> ROW_MAPPER =
            (rs, rowNum) -> new OverdueReaderReportDto(
                    rs.getLong("reader_id"),
                    rs.getString("first_name"),
                    rs.getString("last_name"),
                    rs.getLong("overdue_count"),
                    rs.getTimestamp("oldest_due_date").toInstant()
            );

    private final JdbcTemplate jdbcTemplate;

    Page<OverdueReaderReportDto> findOverdueReaders(Instant now, Pageable pageable) {
        Timestamp cutoff = Timestamp.from(now);

        List<OverdueReaderReportDto> content = jdbcTemplate.query(
                QUERY,
                ROW_MAPPER,
                cutoff,
                pageable.getPageSize(),
                pageable.getOffset()
        );

        long total = Objects.requireNonNull(
                jdbcTemplate.queryForObject(COUNT_QUERY, Long.class, cutoff),
                "Overdue reader count must not be null"
        );

        return new PageImpl<>(content, pageable, total);
    }

}