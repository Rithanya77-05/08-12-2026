package com.bookshelf.service;

import com.bookshelf.dto.LoanDtos.LoanResponse;
import com.bookshelf.enums.Role;
import com.bookshelf.model.Book;
import com.bookshelf.model.Loan;
import com.bookshelf.model.User;
import com.bookshelf.repository.BookRepository;
import com.bookshelf.repository.LoanRepository;
import com.bookshelf.repository.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Service
public class LoanService {

    private final LoanRepository loans;
    private final BookRepository books;
    private final UserRepository users;

    private final int loanDays;
    private final int maxActiveLoans;

    public LoanService(
            LoanRepository loans,
            BookRepository books,
            UserRepository users,
            @Value("${app.library.loan-days:14}") int loanDays,
            @Value("${app.library.max-active-loans:5}") int maxActiveLoans) {

        this.loans = loans;
        this.books = books;
        this.users = users;
        this.loanDays = loanDays;
        this.maxActiveLoans = maxActiveLoans;
    }

    private User user(String email) {
        return users.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private LoanResponse dto(Loan l) {

        String status;
        if (l.getReturnedOn() != null) {
            status = "RETURNED";
        } else if (l.getDueOn().isBefore(LocalDate.now())) {
            status = "OVERDUE";
        } else {
            status = "ACTIVE";
        }

        return new LoanResponse(
                l.getId(),
                l.getBook().getId(),
                l.getBook().getTitle(),
                l.getBook().getAuthor(),
                l.getMember().getId(),
                l.getMember().getName(),
                l.getBorrowedOn(),
                l.getDueOn(),
                l.getReturnedOn(),
                status);
    }

    public List<LoanResponse> all(String email) {
        User u = user(email);

        List<Loan> list = u.getRole() == Role.ADMIN
                ? loans.findAllByOrderByBorrowedOnDescIdDesc()
                : loans.findByMemberIdOrderByBorrowedOnDescIdDesc(u.getId());

        return list.stream().map(this::dto).toList();
    }

    @Transactional
    public LoanResponse borrow(Long bookId, String email) {
        User u = user(email);

        Book book = books.findById(bookId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book not found"));

        if (loans.existsByBookIdAndMemberIdAndReturnedOnIsNull(bookId, u.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already borrowed this book");
        }

        if (loans.countByMemberIdAndReturnedOnIsNull(u.getId()) >= maxActiveLoans) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Borrow limit reached (" + maxActiveLoans + " books at a time)");
        }

        if (book.getAvailableCopies() <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No copies available right now");
        }

        book.setAvailableCopies(book.getAvailableCopies() - 1);
        books.save(book);

        Loan loan = new Loan();
        loan.setBook(book);
        loan.setMember(u);
        loan.setBorrowedOn(LocalDate.now());
        loan.setDueOn(LocalDate.now().plusDays(loanDays));

        return dto(loans.save(loan));
    }

    @Transactional
    public LoanResponse giveBack(Long loanId, String email) {
        User u = user(email);

        Loan loan = loans.findById(loanId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Loan not found"));

        if (loan.getReturnedOn() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This book was already returned");
        }

        boolean admin = u.getRole() == Role.ADMIN;
        boolean owner = loan.getMember().getId().equals(u.getId());

        if (!admin && !owner) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This is not your loan");
        }

        Book book = loan.getBook();
        book.setAvailableCopies(book.getAvailableCopies() + 1);
        books.save(book);

        loan.setReturnedOn(LocalDate.now());

        return dto(loans.save(loan));
    }
}
