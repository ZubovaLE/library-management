package com.zubova.library.book.search;

import jakarta.validation.constraints.Positive;

public record BookSearchFilter(
        String title,
        String author,
        @Positive Long authorId,
        String isbn,
        @Positive Integer publicationYear,
        Boolean available
) {
}