package com.zubova.library.reader.search;

import com.zubova.library.common.response.PageResponse;
import com.zubova.library.common.web.PageableSort;
import com.zubova.library.reader.dto.ReaderDto;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@RequestMapping("/api/readers/search")
@RequiredArgsConstructor
@Tag(name = "Readers", description = "Reader management")
public class ReaderSearchController {

    private final ReaderSearchService readerSearchService;

    @GetMapping
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Readers retrieved"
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
    public PageResponse<ReaderDto> searchReaders(
            @Valid @ModelAttribute @ParameterObject ReaderSearchFilter filter,
            @ParameterObject
            @PageableDefault(size = 20, sort = "id") Pageable pageable
    ) {
        Pageable normalizedPageable = PageableSort.validateAndNormalize(pageable, PageableSort.READER_FIELDS);
        return PageResponse.from(readerSearchService.search(filter, normalizedPageable));
    }

}