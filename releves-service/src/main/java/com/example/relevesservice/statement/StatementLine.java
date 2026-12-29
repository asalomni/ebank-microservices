package com.example.relevesservice.statement;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

import java.math.BigDecimal;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class StatementLine {
    private Long operationId;
    @Column(name = "operation_date")
    private String date;
    @Column(name = "operation_type")
    private String type;
    @Column(precision = 19, scale = 2)
    private BigDecimal amount;
    @Column(precision = 19, scale = 2)
    private BigDecimal balanceAfter;
}
