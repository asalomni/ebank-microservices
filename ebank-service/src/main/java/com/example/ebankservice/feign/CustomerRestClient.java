package com.example.ebankservice.feign;

import com.example.ebankservice.model.Customer;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "CUSTOMER-SERVICE", fallback = CustomerClientFallback.class)
public interface CustomerRestClient {
    // The token is a parameter because the circuit breaker may run this call on another thread
    @GetMapping("/customers/{id}")
    Customer getCustomerById(@PathVariable("id") Long id,
                             @RequestHeader(value = "Authorization", required = false) String authorization);
}
