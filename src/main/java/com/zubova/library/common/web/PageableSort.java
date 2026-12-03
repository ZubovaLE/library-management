package com.zubova.library.common.web;

import com.zubova.library.exception.InvalidSortFieldException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Set;

public final class PageableSort {

    public static final Set<String> BOOK_FIELDS = Set.of(
            "id", "title", "isbn", "publicationYear", "totalCopies", "availableCopies", "author.lastName");
    public static final Set<String> READER_FIELDS = Set.of("id", "firstName", "lastName", "registrationDate");
    public static final Set<String> AUTHOR_FIELDS = Set.of("id", "firstName", "lastName", "middleName");
    public static final Set<String> LOAN_FIELDS = Set.of("id", "loanDate", "dueDate", "returnDate", "status");

    private PageableSort() {
    }

    public static Pageable validateAndNormalize(Pageable pageable, Set<String> allowedFields) {
        Sort sort = pageable.getSort();
        for (Sort.Order order : sort) {
            if (!allowedFields.contains(order.getProperty())) {
                throw new InvalidSortFieldException(order.getProperty());
            }
        }
        if (sort.getOrderFor("id") != null) {
            return pageable;
        }
        return PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                sort.and(Sort.by("id"))
        );
    }

}