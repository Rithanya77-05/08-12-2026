package com.bookshelf.dto;

import java.time.LocalDate;

public class LoanDtos {

    public record LoanResponse(
            Long id,
            Long bookId,
            String bookTitle,
            String bookAuthor,
            Long memberId,
            String memberName,
            LocalDate borrowedOn,
            LocalDate dueOn,
            LocalDate returnedOn,
            String status) {}
}
