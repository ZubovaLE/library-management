package com.zubova.library.reader.search;

import com.zubova.library.common.aop.LogExecutionTime;
import com.zubova.library.reader.Reader;
import com.zubova.library.reader.ReaderMapper;
import com.zubova.library.reader.ReaderRepository;
import com.zubova.library.reader.dto.ReaderDto;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class ReaderSearchService {

    private final ReaderRepository readerRepository;
    private final ReaderMapper readerMapper;

    @LogExecutionTime
    @Transactional(readOnly = true)
    public Page<ReaderDto> search(ReaderSearchFilter filter, Pageable pageable) {
        Specification<Reader> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (StringUtils.hasText(filter.firstName())) {
                predicates.add(cb.like(
                        cb.lower(root.get("firstName")),
                        "%" + filter.firstName().trim().toLowerCase(Locale.ROOT) + "%"
                ));
            }

            if (StringUtils.hasText(filter.lastName())) {
                predicates.add(cb.like(
                        cb.lower(root.get("lastName")),
                        "%" + filter.lastName().trim().toLowerCase(Locale.ROOT) + "%"
                ));
            }

            if (StringUtils.hasText(filter.email())) {
                predicates.add(cb.equal(
                        cb.lower(root.get("email")),
                        filter.email().trim().toLowerCase(Locale.ROOT)
                ));
            }

            if (StringUtils.hasText(filter.phone())) {
                predicates.add(cb.equal(root.get("phone"), filter.phone().trim()));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };

        return readerRepository.findAll(specification, pageable).map(readerMapper::toDto);
    }

}