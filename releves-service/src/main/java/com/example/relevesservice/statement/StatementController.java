package com.example.relevesservice.statement;

import com.example.relevesservice.batch.StatementLauncher;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;

@RestController
@RequestMapping("/statements")
public class StatementController {
    record RunResult(String month, long statements) {}

    private final StatementRepository repository;
    private final StatementLauncher launcher;

    public StatementController(StatementRepository repository, StatementLauncher launcher) {
        this.repository = repository;
        this.launcher = launcher;
    }

    /** Returns the number of statements stored for the month: it stays the same after a second run. */
    @PostMapping("/run")
    @PreAuthorize("hasRole('ADVISOR')")
    public RunResult run(@RequestParam YearMonth month) {
        if (!month.isBefore(YearMonth.now(ZoneOffset.UTC)))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The month is not over");
        if (!launcher.run(month))
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "The job failed, see the service logs");
        return new RunResult(month.toString(), repository.countByMonth(month.toString()));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('CLIENT')")
    public List<Statement> mine(@AuthenticationPrincipal Jwt jwt) {
        return repository.findByOwnerIdOrderByMonthDescAccountIdAsc(jwt.getSubject());
    }

    @GetMapping("/{id}/download")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<byte[]> download(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        Statement statement = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!jwt.getSubject().equals(statement.getOwnerId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        String name = "releve-" + statement.getAccountId() + "-" + statement.getMonth() + ".pdf";
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(name).build().toString())
                .body(StatementPdf.create(statement));
    }
}
