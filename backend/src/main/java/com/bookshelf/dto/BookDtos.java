package com.bookshelf.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

public class BookDtos {

    public record BookRequest(
            @NotBlank @Size(max = 200) String title,
            @NotBlank @Size(max = 140) String author,
            @Size(max = 40) String isbn,
            @Size(max = 60) String genre,
            @Size(max = 2000) String description,
            @NotNull @Min(1) @Max(1000) Integer totalCopies) {}

    public record BookResponse(
            Long id,
            String title,
            String author,
            String isbn,
            String genre,
            String description,
            int totalCopies,
            int availableCopies,
            LocalDateTime createdAt) {}
}
