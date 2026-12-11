package com.bookshelf.controller;

import com.bookshelf.dto.LoanDtos.LoanResponse;
import com.bookshelf.service.LoanService;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/loans")
public class LoanController {

    private final LoanService service;

    public LoanController(LoanService service) {
        this.service = service;
    }

    // Members see their own loans, admins see every loan
    @GetMapping
    public List<LoanResponse> all(Authentication a) {
        return service.all(a.getName());
    }

    @PostMapping("/borrow/{bookId}")
    public LoanResponse borrow(@PathVariable Long bookId, Authentication a) {
        return service.borrow(bookId, a.getName());
    }

    @PutMapping("/{id}/return")
    public LoanResponse giveBack(@PathVariable Long id, Authentication a) {
        return service.giveBack(id, a.getName());
    }
}
