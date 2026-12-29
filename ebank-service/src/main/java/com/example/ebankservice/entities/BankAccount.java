package com.example.ebankservice.entities;

import com.example.ebankservice.model.Customer;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BankAccount {

    @Id
    private String id;

    private Instant createdAt;
    @Column(precision = 19, scale = 2)
    private BigDecimal balance;
    private String type;
    private long customerId;
    // Keycloak user ID of the owner
    private String ownerId;

    @Transient
    private Customer customer;
}
