package com.zubova.library.common.web;

import com.zubova.library.author.AuthorService;
import com.zubova.library.author.dto.AuthorRequestDto;
import com.zubova.library.book.BookService;
import com.zubova.library.book.dto.BookRequestDto;
import com.zubova.library.reader.ReaderService;
import com.zubova.library.reader.dto.ReaderRequestDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WithMockUser(roles = "ADMIN")
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:api_contract_test",
        "spring.liquibase.contexts="
})
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Transactional
@TestPropertySource("classpath:security-test.properties")
class ApiContractHttpTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthorService authorService;

    @Autowired
    private BookService bookService;

    @Autowired
    private ReaderService readerService;

    @ParameterizedTest
    @CsvSource({
            "/api/books, unknownField",
            "/api/books/search, unknownField",
            "/api/authors, unknownField",
            "/api/readers, unknownField",
            "/api/loans/overdue, unknownField",
            "/api/loans/reader/1, unknownField",
            "/api/books, version",
            "/api/readers/search, unknownField"
    })
    void unsupportedSortFieldReturnsBadRequest(String endpoint, String field) throws Exception {
        mockMvc.perform(get(endpoint).param("sort", field))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("Unsupported sort field: " + field));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/books", "/api/books/search"})
    void sortingAndPaginationProduceStableOrder(String endpoint) throws Exception {
        long firstAuthorId = createAuthor("Adams");
        long secondAuthorId = createAuthor("Martin");
        long olderBookId = createBook(firstAuthorId, "9780132350884", 2000);
        long firstBookId = createBook(secondAuthorId, "9780321356680", 2020);
        long secondBookId = createBook(secondAuthorId, "9780134685991", 2020);

        mockMvc.perform(get(endpoint)
                        .param("sort", "publicationYear,desc")
                        .param("page", "0")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(firstBookId))
                .andExpect(jsonPath("$.totalElements").value(3));

        mockMvc.perform(get(endpoint)
                        .param("sort", "publicationYear,desc")
                        .param("page", "1")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(secondBookId));

        mockMvc.perform(get(endpoint)
                        .param("sort", "author.lastName,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(olderBookId))
                .andExpect(jsonPath("$.content[1].id").value(firstBookId))
                .andExpect(jsonPath("$.content[2].id").value(secondBookId));
    }

    @Test
    void positivePublicationYearIsAccepted() throws Exception {
        long bookId = createBook(createAuthor("Smith"), "9780132350884", 1000);

        mockMvc.perform(get("/api/books/search")
                        .param("publicationYear", "1000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(bookId));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void invalidPublicationYearReturnsBadRequest(int year) throws Exception {
        mockMvc.perform(get("/api/books/search")
                        .param("publicationYear", String.valueOf(year)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.publicationYear").exists());
    }

    @Test
    void missingReaderHistoryReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/loans/reader/{readerId}", Long.MAX_VALUE))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void existingReaderWithoutLoansReturnsEmptyPage() throws Exception {
        long readerId = readerService.create(
                new ReaderRequestDto("Alan", "Turing", "alan@example.com", "+79161234567")
        ).id();

        mockMvc.perform(get("/api/loans/reader/{readerId}", readerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void malformedJsonReturnsProblemDetail() throws Exception {
        mockMvc.perform(post("/api/books")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void validationErrorPreservesFieldErrors() throws Exception {
        mockMvc.perform(post("/api/readers")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.firstName").exists())
                .andExpect(jsonPath("$.errors.lastName").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.phone").exists());
    }

    @ParameterizedTest
    @CsvSource({
            "firstName, ala",
            "lastName, TURING",
            "email, ALAN@EXAMPLE.COM",
            "phone, +79161234567"
    })
    void readerSearchSupportsIndividualFilters(String field, String value) throws Exception {
        long readerId = readerService.create(
                new ReaderRequestDto("Alan", "Turing", "alan@example.com", "+79161234567")).id();

        readerService.create(new ReaderRequestDto("Grace", "Hopper", "grace@example.com", "+79161234568"));

        mockMvc.perform(get("/api/readers/search").param(field, value))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(readerId));
    }

    @Test
    void readerSearchCombinesFilters() throws Exception {
        long readerId = readerService.create(
                new ReaderRequestDto("Alan", "Turing", "alan@example.com", "+79161234567")).id();

        readerService.create(new ReaderRequestDto("Alan", "Smith", "smith@example.com", "+79161234568"));

        mockMvc.perform(get("/api/readers/search")
                        .param("firstName", "Alan")
                        .param("lastName", "Turing"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(readerId));
    }

    @ParameterizedTest
    @CsvSource({
            "page, -1",
            "size, 0",
            "size, 101"
    })
    void invalidReportPaginationReturnsBadRequest(String parameter, String value) throws Exception {
        mockMvc.perform(get("/api/reports/overdue-readers")
                        .param(parameter, value))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));
    }

    private long createAuthor(String lastName) {
        return authorService.create(new AuthorRequestDto("John", lastName, null)).id();
    }

    private long createBook(long authorId, String isbn, int publicationYear) {
        return bookService.create(new BookRequestDto("Book " + isbn, authorId, isbn, publicationYear, 1)).id();
    }

}