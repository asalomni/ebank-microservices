package com.example.relevesservice.ebank;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "EBANK-SERVICE")
public interface EbankClient {
    @GetMapping("/operations")
    List<OperationDto> operations(@RequestParam("month") String month,
                                  @RequestHeader("Authorization") String authorization);
}
