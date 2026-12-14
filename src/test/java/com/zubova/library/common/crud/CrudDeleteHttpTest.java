package com.zubova.library.common.crud;

import com.zubova.library.author.AuthorRepository;
import com.zubova.library.author.AuthorService;
import com.zubova.library.author.dto.AuthorRequestDto;
import com.zubova.library.book.BookRepository;
import com.zubova.library.book.BookService;
import com.zubova.library.book.dto.BookRequestDto;
import com.zubova.library.bookloan.BookLoanRepository;
import com.zubova.library.bookloan.BookLoanService;
import com.zubova.library.bookloan.dto.BookLoanRequestDto;
import com.zubova.library.reader.ReaderRepository;
import com.zubova.library.reader.ReaderService;
import com.zubova.library.reader.dto.ReaderRequestDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.liquibase.contexts=")
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@ExtendWith(OutputCaptureExtension.class)
@TestPropertySource("classpath:security-test.properties")
@WithMockUser(roles = "ADMIN")
class CrudDeleteHttpTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthorService authorService;

    @Autowired
    private BookService bookService;

    @Autowired
    private ReaderService readerService;

    @Autowired
    private BookLoanService loanService;

    @Autowired
    private BookLoanRepository loanRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private ReaderRepository readerRepository;

    @Autowired
    private AuthorRepository authorRepository;

    @BeforeEach
    void cleanDatabase() {
        loanRepository.deleteAll();
        bookRepository.deleteAll();
        readerRepository.deleteAll();
        authorRepository.deleteAll();
    }

    @Test
    void deletingUnrelatedResourcesReturnsNoContent(CapturedOutput output) throws Exception {
        long authorId = createAuthor();
        long bookId = createBook(authorId);
        long readerId = createReader();

        mockMvc.perform(delete("/api/books/{id}", bookId).with(csrf())).andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/readers/{id}", readerId).with(csrf())).andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/authors/{id}", authorId).with(csrf())).andExpect(status().isNoContent());

        assertEquals(0, bookRepository.count());
        assertEquals(0, readerRepository.count());
        assertEquals(0, authorRepository.count());
        assertTrue(output.getAll().contains("operation=DELETE service=AuthorService id=" + authorId));
    }

    @Test
    void deletingMissingResourcesReturnsNotFound() throws Exception {
        mockMvc.perform(delete("/api/books/{id}", Long.MAX_VALUE).with(csrf())).andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/readers/{id}", Long.MAX_VALUE).with(csrf())).andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/authors/{id}", Long.MAX_VALUE).with(csrf())).andExpect(status().isNotFound());
    }

    @Test
    void deletingAuthorWithBooksReturnsConflict(CapturedOutput output) throws Exception {
        long authorId = createAuthor();
        createBook(authorId);

        mockMvc.perform(delete("/api/authors/{id}", authorId).with(csrf())).andExpect(status().isConflict());

        assertTrue(authorRepository.existsById(authorId));
        assertEquals(1, bookRepository.count());
        assertFalse(output.getAll().contains("operation=DELETE service=AuthorService id=" + authorId));
    }

    @Test
    void deletingResourcesWithLoanHistoryReturnsConflict() throws Exception {
        long bookId = createBook(createAuthor());
        long readerId = createReader();
        long loanId = loanService.borrowBook(new BookLoanRequestDto(
                bookId,
                readerId,
                Instant.now().plus(7, ChronoUnit.DAYS)
        )).id();

        mockMvc.perform(delete("/api/books/{id}", bookId).with(csrf())).andExpect(status().isConflict());
        mockMvc.perform(delete("/api/readers/{id}", readerId).with(csrf())).andExpect(status().isConflict());
        loanService.returnBook(loanId);
        mockMvc.perform(delete("/api/books/{id}", bookId).with(csrf())).andExpect(status().isConflict());
        mockMvc.perform(delete("/api/readers/{id}", readerId).with(csrf())).andExpect(status().isConflict());

        assertTrue(bookRepository.existsById(bookId));
        assertTrue(readerRepository.existsById(readerId));
        assertTrue(loanRepository.existsById(loanId));
    }

    private long createAuthor() {
        return authorService.create(new AuthorRequestDto("Ada", "Lovelace", null)).id();
    }

    private long createBook(long authorId) {
        return bookService.create(new BookRequestDto("Concurrency in Practice", authorId, "9780132350884", 2020, 1)).id();
    }

    private long createReader() {
        return readerService.create(new ReaderRequestDto("Alan", "Turing", "alan@example.com", "+79161234567")).id();
    }

}