package com.example.relevesservice.statement;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StatementRepository extends JpaRepository<Statement, Long> {
    Optional<Statement> findByAccountIdAndMonth(String accountId, String month);
    List<Statement> findByOwnerIdOrderByMonthDescAccountIdAsc(String ownerId);
    long countByMonth(String month);
}
