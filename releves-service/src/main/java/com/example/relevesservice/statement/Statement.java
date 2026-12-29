package com.example.relevesservice.statement;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** The database itself refuses two statements for the same account and month. */
@Entity
@Table(name = "account_statement",
        uniqueConstraints = @UniqueConstraint(columnNames = {"account_id", "period_month"}))
@Getter
@Setter
public class Statement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_id", nullable = false)
    private String accountId;
    private String ownerId;
    @Column(name = "period_month", nullable = false)
    private String month; // for example 2026-11

    @Column(precision = 19, scale = 2)
    private BigDecimal openingBalance;
    @Column(precision = 19, scale = 2)
    private BigDecimal closingBalance;
    @Column(precision = 19, scale = 2)
    private BigDecimal totalDebits;
    @Column(precision = 19, scale = 2)
    private BigDecimal totalCredits;
    private Instant generatedAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @OrderColumn(name = "line_number")
    private List<StatementLine> lines = new ArrayList<>();
}
