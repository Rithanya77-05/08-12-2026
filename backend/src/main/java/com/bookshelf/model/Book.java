package com.bookshelf.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "books")
public class Book {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 140)
    private String author;

    @Column(length = 40)
    private String isbn;

    @Column(length = 60)
    private String genre;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false)
    private int totalCopies = 1;

    @Column(nullable = false)
    private int availableCopies = 1;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    public Book() {}

    @PreUpdate
    public void touch() { updatedAt = LocalDateTime.now(); }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String v) { title = v; }
    public String getAuthor() { return author; }
    public void setAuthor(String v) { author = v; }
    public String getIsbn() { return isbn; }
    public void setIsbn(String v) { isbn = v; }
    public String getGenre() { return genre; }
    public void setGenre(String v) { genre = v; }
    public String getDescription() { return description; }
    public void setDescription(String v) { description = v; }
    public int getTotalCopies() { return totalCopies; }
    public void setTotalCopies(int v) { totalCopies = v; }
    public int getAvailableCopies() { return availableCopies; }
    public void setAvailableCopies(int v) { availableCopies = v; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
