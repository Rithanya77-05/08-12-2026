package com.bookshelf.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "loans")
public class Loan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "member_id", nullable = false)
    private User member;

    @Column(nullable = false)
    private LocalDate borrowedOn;

    @Column(nullable = false)
    private LocalDate dueOn;

    private LocalDate returnedOn;

    public Loan() {}

    public Long getId() { return id; }
    public Book getBook() { return book; }
    public void setBook(Book v) { book = v; }
    public User getMember() { return member; }
    public void setMember(User v) { member = v; }
    public LocalDate getBorrowedOn() { return borrowedOn; }
    public void setBorrowedOn(LocalDate v) { borrowedOn = v; }
    public LocalDate getDueOn() { return dueOn; }
    public void setDueOn(LocalDate v) { dueOn = v; }
    public LocalDate getReturnedOn() { return returnedOn; }
    public void setReturnedOn(LocalDate v) { returnedOn = v; }
}
