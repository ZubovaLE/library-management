package com.zubova.library.reader.search;

import jakarta.validation.constraints.Size;

public record ReaderSearchFilter(
        @Size(max = 100) String firstName,
        @Size(max = 100) String lastName,
        @Size(max = 255) String email,
        @Size(max = 16) String phone
) {
}