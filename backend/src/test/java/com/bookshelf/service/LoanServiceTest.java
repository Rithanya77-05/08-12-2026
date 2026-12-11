package com.bookshelf.service;

import com.bookshelf.dto.LoanDtos.LoanResponse;
import com.bookshelf.enums.Role;
import com.bookshelf.model.Book;
import com.bookshelf.model.Loan;
import com.bookshelf.model.User;
import com.bookshelf.repository.BookRepository;
import com.bookshelf.repository.LoanRepository;
import com.bookshelf.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoanServiceTest {

    @Mock
    private LoanRepository loans;

    @Mock
    private BookRepository books;

    @Mock
    private UserRepository users;

    private LoanService service;

    @BeforeEach
    void setUp() {
        service = new LoanService(loans, books, users, 14, 5);
    }

    private Book book(int total, int available) {
        Book b = new Book();
        b.setTitle("Clean Code");
        b.setAuthor("Robert Martin");
        b.setTotalCopies(total);
        b.setAvailableCopies(available);
        return b;
    }

    private User member(long id) {
        User u = mock(User.class);
        when(u.getId()).thenReturn(id);
        return u;
    }

    @Test
    void borrowShouldReduceAvailableCopiesAndSetDueDate() {
        User member = member(1L);
        Book book = book(3, 3);

        when(users.findByEmail("m@test.com")).thenReturn(Optional.of(member));
        when(books.findById(10L)).thenReturn(Optional.of(book));
        when(loans.save(any(Loan.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        LoanResponse response = service.borrow(10L, "m@test.com");

        assertEquals(2, book.getAvailableCopies());
        assertEquals("ACTIVE", response.status());
        assertEquals(LocalDate.now().plusDays(14), response.dueOn());
        assertNull(response.returnedOn());
        verify(books).save(book);
    }

    @Test
    void borrowShouldRejectWhenNoCopiesAreAvailable() {
        User member = member(1L);
        Book book = book(2, 0);

        when(users.findByEmail("m@test.com")).thenReturn(Optional.of(member));
        when(books.findById(10L)).thenReturn(Optional.of(book));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.borrow(10L, "m@test.com")
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(loans, never()).save(any(Loan.class));
    }

    @Test
    void borrowShouldRejectSecondCopyOfSameBook() {
        User member = member(1L);

        when(users.findByEmail("m@test.com")).thenReturn(Optional.of(member));
        when(books.findById(10L)).thenReturn(Optional.of(book(3, 3)));
        when(loans.existsByBookIdAndMemberIdAndReturnedOnIsNull(eq(10L), eq(1L)))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.borrow(10L, "m@test.com")
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(loans, never()).save(any(Loan.class));
    }

    @Test
    void borrowShouldRejectWhenMemberReachedTheLimit() {
        User member = member(1L);

        when(users.findByEmail("m@test.com")).thenReturn(Optional.of(member));
        when(books.findById(10L)).thenReturn(Optional.of(book(3, 3)));
        when(loans.countByMemberIdAndReturnedOnIsNull(1L)).thenReturn(5L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.borrow(10L, "m@test.com")
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(loans, never()).save(any(Loan.class));
    }

    @Test
    void returnShouldRestoreAvailableCopy() {
        User member = member(1L);
        Book book = book(3, 2);

        Loan loan = new Loan();
        loan.setBook(book);
        loan.setMember(member);
        loan.setBorrowedOn(LocalDate.now().minusDays(3));
        loan.setDueOn(LocalDate.now().plusDays(11));

        when(users.findByEmail("m@test.com")).thenReturn(Optional.of(member));
        when(loans.findById(5L)).thenReturn(Optional.of(loan));
        when(loans.save(any(Loan.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        LoanResponse response = service.giveBack(5L, "m@test.com");

        assertEquals(3, book.getAvailableCopies());
        assertEquals("RETURNED", response.status());
        assertEquals(LocalDate.now(), response.returnedOn());
        verify(books).save(book);
    }

    @Test
    void returnShouldRejectAnotherMembersLoan() {
        User owner = member(1L);
        User other = member(2L);

        Loan loan = new Loan();
        loan.setBook(book(3, 2));
        loan.setMember(owner);
        loan.setBorrowedOn(LocalDate.now());
        loan.setDueOn(LocalDate.now().plusDays(14));

        when(users.findByEmail("other@test.com")).thenReturn(Optional.of(other));
        when(loans.findById(5L)).thenReturn(Optional.of(loan));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.giveBack(5L, "other@test.com")
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(loans, never()).save(any(Loan.class));
    }

    @Test
    void returnShouldRejectLoanThatIsAlreadyReturned() {
        User member = mock(User.class);

        Loan loan = new Loan();
        loan.setReturnedOn(LocalDate.now());

        when(users.findByEmail("m@test.com")).thenReturn(Optional.of(member));
        when(loans.findById(5L)).thenReturn(Optional.of(loan));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.giveBack(5L, "m@test.com")
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void adminShouldSeeAllLoans() {
        User admin = mock(User.class);
        when(admin.getRole()).thenReturn(Role.ADMIN);
        when(users.findByEmail("admin@test.com")).thenReturn(Optional.of(admin));
        when(loans.findAllByOrderByBorrowedOnDescIdDesc()).thenReturn(List.of());

        assertTrue(service.all("admin@test.com").isEmpty());

        verify(loans, never()).findByMemberIdOrderByBorrowedOnDescIdDesc(any());
    }

    @Test
    void memberShouldSeeOnlyOwnLoans() {
        User member = mock(User.class);
        when(member.getId()).thenReturn(1L);
        when(member.getRole()).thenReturn(Role.MEMBER);
        when(users.findByEmail("m@test.com")).thenReturn(Optional.of(member));
        when(loans.findByMemberIdOrderByBorrowedOnDescIdDesc(1L)).thenReturn(List.of());

        assertTrue(service.all("m@test.com").isEmpty());

        verify(loans, never()).findAllByOrderByBorrowedOnDescIdDesc();
    }
}
