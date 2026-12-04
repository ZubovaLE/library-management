package com.zubova.library.bookloan.report;

import com.zubova.library.common.aop.LogExecutionTime;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

@Service
@RequiredArgsConstructor
public class OverdueReaderReportService {

    private final OverdueReaderReportRepository repository;
    private final Clock clock;

    @LogExecutionTime
    @Transactional(readOnly = true)
    public Page<OverdueReaderReportDto> getOverdueReaders(Pageable pageable) {
        return repository.findOverdueReaders(clock.instant(), pageable);
    }

}