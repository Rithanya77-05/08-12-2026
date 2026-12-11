package com.bookshelf.service;

import com.bookshelf.dto.BookDtos.*;
import com.bookshelf.model.Book;
import com.bookshelf.repository.BookRepository;
import com.bookshelf.repository.LoanRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    private BookRepository books;

    @Mock
    private LoanRepository loans;

    @InjectMocks
    private BookService service;

    private Book book(int total, int available) {
        Book b = new Book();
        b.setTitle("Old title");
        b.setAuthor("Old author");
        b.setTotalCopies(total);
        b.setAvailableCopies(available);
        return b;
    }

    @Test
    void createShouldTrimTextAndMakeAllCopiesAvailable() {
        when(books.save(any(Book.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        BookRequest request = new BookRequest(
                "  Clean Code  ", "  Robert Martin  ", "  ", "Technology", null, 3);

        BookResponse response = service.create(request);

        assertEquals("Clean Code", response.title());
        assertEquals("Robert Martin", response.author());
        assertNull(response.isbn());
        assertEquals(3, response.totalCopies());
        assertEquals(3, response.availableCopies());
    }

    @Test
    void updateShouldKeepCopiesThatAreOnLoan() {
        Book existing = book(5, 2); // 3 copies on loan

        when(books.findById(1L)).thenReturn(Optional.of(existing));
        when(books.save(any(Book.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        BookRequest request = new BookRequest("New title", "New author", null, null, null, 8);

        BookResponse response = service.update(1L, request);

        assertEquals("New title", response.title());
        assertEquals(8, response.totalCopies());
        assertEquals(5, response.availableCopies()); // 8 total - 3 on loan
    }

    @Test
    void updateShouldRejectTotalBelowCopiesOnLoan() {
        Book existing = book(5, 1); // 4 copies on loan

        when(books.findById(1L)).thenReturn(Optional.of(existing));

        BookRequest request = new BookRequest("Title", "Author", null, null, null, 3);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.update(1L, request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(books, never()).save(any(Book.class));
    }

    @Test
    void deleteShouldRejectBookWithLoanHistory() {
        when(books.findById(1L)).thenReturn(Optional.of(book(1, 1)));
        when(loans.existsByBookId(1L)).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.delete(1L)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(books, never()).delete(any(Book.class));
    }

    @Test
    void deleteShouldRemoveBookWithoutHistory() {
        Book existing = book(1, 1);

        when(books.findById(1L)).thenReturn(Optional.of(existing));
        when(loans.existsByBookId(1L)).thenReturn(false);

        service.delete(1L);

        verify(books).delete(existing);
    }

    @Test
    void searchShouldUseTitleAndAuthorQuery() {
        when(books.findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCaseOrderByTitleAsc("code", "code"))
                .thenReturn(List.of());

        assertTrue(service.all("  code ").isEmpty());

        verify(books, never()).findAllByOrderByTitleAsc();
    }

    @Test
    void blankSearchShouldReturnEveryBook() {
        when(books.findAllByOrderByTitleAsc()).thenReturn(List.of());

        assertTrue(service.all("  ").isEmpty());

        verify(books).findAllByOrderByTitleAsc();
    }
}
