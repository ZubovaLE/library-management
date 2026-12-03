package com.zubova.library.book.search;

import com.zubova.library.book.dto.BookDto;
import com.zubova.library.common.response.PageResponse;
import com.zubova.library.common.web.PageableSort;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/books/search")
@RequiredArgsConstructor
public class BookSearchController {

    private final BookSearchService bookSearchService;

    @GetMapping
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Books retrieved"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid request parameters",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            )
    })
    public PageResponse<BookDto> searchBooks(@Valid @ModelAttribute BookSearchFilter filter,
                                             @ParameterObject
                                             @PageableDefault(size = 20, sort = "id")
                                             Pageable pageable) {
        Pageable normalizedPageable = PageableSort.validateAndNormalize(pageable, PageableSort.BOOK_FIELDS);
        return PageResponse.from(bookSearchService.search(filter, normalizedPageable));
    }

}