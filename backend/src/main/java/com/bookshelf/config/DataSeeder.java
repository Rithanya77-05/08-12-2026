package com.bookshelf.config;

import com.bookshelf.enums.Role;
import com.bookshelf.model.Book;
import com.bookshelf.model.User;
import com.bookshelf.repository.BookRepository;
import com.bookshelf.repository.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Adds a demo admin account and a few sample books on first start (empty database).
 * Turn it off with SEED_DEMO_DATA=false. Change the demo password before any real use.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository users;
    private final BookRepository books;
    private final PasswordEncoder encoder;
    private final boolean enabled;

    public DataSeeder(
            UserRepository users,
            BookRepository books,
            PasswordEncoder encoder,
            @Value("${app.seed.enabled:true}") boolean enabled) {

        this.users = users;
        this.books = books;
        this.encoder = encoder;
        this.enabled = enabled;
    }

    @Override
    public void run(String... args) {
        if (!enabled) {
            return;
        }

        if (users.count() == 0) {
            users.save(new User(
                    "Library Admin",
                    "admin@bookshelf.com",
                    encoder.encode("Admin@12345"),
                    Role.ADMIN));
        }

        if (books.count() == 0) {
            add("Clean Code", "Robert C. Martin", "9780132350884", "Technology",
                    "A handbook of agile software craftsmanship.", 3);
            add("The Pragmatic Programmer", "Andrew Hunt, David Thomas", "9780135957059", "Technology",
                    "Practical advice for working developers.", 2);
            add("To Kill a Mockingbird", "Harper Lee", "9780061120084", "Fiction",
                    "A story of justice and childhood in the American South.", 4);
            add("1984", "George Orwell", "9780451524935", "Fiction",
                    "A dystopian novel about surveillance and control.", 3);
            add("Sapiens", "Yuval Noah Harari", "9780062316097", "History",
                    "A brief history of humankind.", 2);
            add("Atomic Habits", "James Clear", "9780735211292", "Self-help",
                    "Small changes that lead to remarkable results.", 5);
            add("The Alchemist", "Paulo Coelho", "9780062315007", "Fiction",
                    "A shepherd's journey to find his personal legend.", 3);
            add("Wings of Fire", "A. P. J. Abdul Kalam", "9788173711466", "Biography",
                    "The autobiography of India's Missile Man.", 3);
        }
    }

    private void add(String title, String author, String isbn, String genre, String description, int copies) {
        Book b = new Book();
        b.setTitle(title);
        b.setAuthor(author);
        b.setIsbn(isbn);
        b.setGenre(genre);
        b.setDescription(description);
        b.setTotalCopies(copies);
        b.setAvailableCopies(copies);
        books.save(b);
    }
}
