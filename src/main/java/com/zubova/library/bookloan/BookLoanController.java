package com.zubova.library.bookloan;

import com.zubova.library.bookloan.dto.BookLoanDto;
import com.zubova.library.bookloan.dto.BookLoanRequestDto;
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
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/loans")
@RequiredArgsConstructor
public class BookLoanController {

    private final BookLoanService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookLoanDto borrowBook(@Valid @RequestBody BookLoanRequestDto request) {
        return service.borrowBook(request);
    }

    @PutMapping("/{id}/return")
    public BookLoanDto returnBook(@PathVariable Long id) {
        return service.returnBook(id);
    }

    @GetMapping("/reader/{readerId}")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Reader loan history retrieved"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid request parameters",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Reader not found",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            )
    })
    public PageResponse<BookLoanDto> getReaderLoanHistory(@PathVariable Long readerId,
                                                          @ParameterObject
                                                          @PageableDefault(
                                                                  size = 20,
                                                                  sort = "loanDate",
                                                                  direction = Sort.Direction.DESC
                                                          ) Pageable pageable) {
        Pageable normalizedPageable = PageableSort.validateAndNormalize(pageable, PageableSort.LOAN_FIELDS);
        return PageResponse.from(service.getReaderLoanHistory(readerId, normalizedPageable));
    }

    @GetMapping("/overdue")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Overdue loans retrieved"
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
    public PageResponse<BookLoanDto> getOverdueLoans(
            @ParameterObject
            @PageableDefault(size = 20, sort = "dueDate")
            Pageable pageable) {
        Pageable normalizedPageable = PageableSort.validateAndNormalize(pageable, PageableSort.LOAN_FIELDS);
        return PageResponse.from(service.getOverdueLoans(normalizedPageable));
    }

}