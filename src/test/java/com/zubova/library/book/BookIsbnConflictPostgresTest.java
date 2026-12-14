package com.zubova.library.book;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zubova.library.author.AuthorService;
import com.zubova.library.author.dto.AuthorRequestDto;
import com.zubova.library.book.dto.BookRequestDto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@TestPropertySource("classpath:security-test.properties")
class BookIsbnConflictPostgresTest {

    @Container
    static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AuthorService authorService;

    @Autowired
    private BookRepository bookRepository;

    @MockitoSpyBean
    private BookCrudService bookCrudService;

    @Test
    void concurrentCreationWithSameIsbnReturnsConflict() throws Exception {
        long authorId = authorService.create(
                new AuthorRequestDto("Robert", "Martin", null)).id();
        String isbn = "9780132350884";
        String requestBody = objectMapper.writeValueAsString(
                new BookRequestDto("Clean Code", authorId, isbn, 2008, 3));

        CyclicBarrier bothChecked = new CyclicBarrier(2);

        doAnswer(invocation -> {
            boolean exists = (boolean) invocation.callRealMethod();
            assertFalse(exists);

            bothChecked.await(10, TimeUnit.SECONDS);

            return exists;
        }).when(bookCrudService).existsByIsbn(isbn);

        Callable<MvcResult> createBook = () -> mockMvc.perform(
                post("/api/books")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
        ).andReturn();

        try (var pool = Executors.newFixedThreadPool(2)) {
            var first = pool.submit(createBook);
            var second = pool.submit(createBook);

            MvcResult firstResult = first.get(30, TimeUnit.SECONDS);
            MvcResult secondResult = second.get(30, TimeUnit.SECONDS);

            int firstStatus = firstResult.getResponse().getStatus();
            int secondStatus = secondResult.getResponse().getStatus();

            assertEquals(201, Math.min(firstStatus, secondStatus));
            assertEquals(409, Math.max(firstStatus, secondStatus));

            MvcResult conflict = firstStatus == 409 ? firstResult : secondResult;

            jsonPath("$.detail")
                    .value("A resource with the same unique value already exists")
                    .match(conflict);
        }

        assertEquals(1, bookRepository.count());
    }

}