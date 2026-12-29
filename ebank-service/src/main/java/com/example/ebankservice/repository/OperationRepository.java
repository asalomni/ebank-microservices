package com.example.ebankservice.repository;

import com.example.ebankservice.entities.Operation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface OperationRepository extends JpaRepository<Operation, Long> {

    @Query("select o from Operation o where o.date >= :from and o.date < :to order by o.date, o.id")
    List<Operation> findInPeriod(@Param("from") Instant from, @Param("to") Instant to);

    @Query("""
            select o from Operation o
            where o.accountId = :accountId and o.date >= :from and o.date < :to
            order by o.date, o.id""")
    List<Operation> findInPeriod(@Param("accountId") String accountId,
                                 @Param("from") Instant from, @Param("to") Instant to);
}
