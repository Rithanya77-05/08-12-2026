package com.bookshelf.service;

import com.bookshelf.dto.BookDtos.*;
import com.bookshelf.model.Book;
import com.bookshelf.repository.BookRepository;
import com.bookshelf.repository.LoanRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class BookService {

    private final BookRepository books;
    private final LoanRepository loans;

    public BookService(BookRepository books, LoanRepository loans) {
        this.books = books;
        this.loans = loans;
    }

    private Book find(Long id) {
        return books.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book not found"));
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private BookResponse dto(Book b) {
        return new BookResponse(
                b.getId(), b.getTitle(), b.getAuthor(), b.getIsbn(), b.getGenre(),
                b.getDescription(), b.getTotalCopies(), b.getAvailableCopies(), b.getCreatedAt());
    }

    public List<BookResponse> all(String query) {
        List<Book> list;

        if (query == null || query.isBlank()) {
            list = books.findAllByOrderByTitleAsc();
        } else {
            String q = query.trim();
            list = books.findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCaseOrderByTitleAsc(q, q);
        }

        return list.stream().map(this::dto).toList();
    }

    public BookResponse get(Long id) {
        return dto(find(id));
    }

    public BookResponse create(BookRequest r) {
        Book b = new Book();
        b.setTitle(r.title().trim());
        b.setAuthor(r.author().trim());
        b.setIsbn(clean(r.isbn()));
        b.setGenre(clean(r.genre()));
        b.setDescription(clean(r.description()));
        b.setTotalCopies(r.totalCopies());
        b.setAvailableCopies(r.totalCopies());

        return dto(books.save(b));
    }

    public BookResponse update(Long id, BookRequest r) {
        Book b = find(id);

        // copies currently on loan stay on loan; only the shelf stock changes
        int onLoan = b.getTotalCopies() - b.getAvailableCopies();
        int newAvailable = r.totalCopies() - onLoan;

        if (newAvailable < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Total copies cannot be less than the " + onLoan + " copies currently on loan");
        }

        b.setTitle(r.title().trim());
        b.setAuthor(r.author().trim());
        b.setIsbn(clean(r.isbn()));
        b.setGenre(clean(r.genre()));
        b.setDescription(clean(r.description()));
        b.setTotalCopies(r.totalCopies());
        b.setAvailableCopies(newAvailable);

        return dto(books.save(b));
    }

    public void delete(Long id) {
        Book b = find(id);

        if (loans.existsByBookId(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This book has loan history and cannot be deleted");
        }

        books.delete(b);
    }
}
