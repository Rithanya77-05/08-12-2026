package com.bookshelf.repository;

import com.bookshelf.model.Loan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LoanRepository extends JpaRepository<Loan, Long> {

    List<Loan> findAllByOrderByBorrowedOnDescIdDesc();

    List<Loan> findByMemberIdOrderByBorrowedOnDescIdDesc(Long memberId);

    boolean existsByBookIdAndMemberIdAndReturnedOnIsNull(Long bookId, Long memberId);

    long countByMemberIdAndReturnedOnIsNull(Long memberId);

    boolean existsByBookId(Long bookId);
}
