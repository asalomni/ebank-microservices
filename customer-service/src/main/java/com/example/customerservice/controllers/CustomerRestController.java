
package com.example.customerservice.controllers;

import com.example.customerservice.entities.Customer;
import com.example.customerservice.service.CustomerService;
import org.springframework.security.access.prepost.PostAuthorize;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class CustomerRestController {

    private CustomerService customerService;

    public CustomerRestController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping("/customers")
    @PreAuthorize("hasRole('ADVISOR')")
    public List<Customer> getAllCustomers() {
        return customerService.getAllCustomers();
    }

    @GetMapping("/customers/me")
    @PreAuthorize("hasRole('CLIENT')")
    public Customer me(@AuthenticationPrincipal Jwt jwt) {
        return customerService.findByOwner(jwt.getSubject());
    }

    // An advisor (or the chatbot) reads everyone, a client only their own record
    @GetMapping("/customers/{id}")
    @PostAuthorize("hasAnyRole('ADVISOR', 'BOT') or returnObject.ownerId == authentication.name")
    public Customer findCustomerById(@PathVariable Long id) {
        return customerService.findCustomerById(id);
    }

    @PostMapping("/customers")
    @PreAuthorize("hasRole('ADVISOR')")
    public Customer saveCustomer(@RequestBody Customer customer) {
        return customerService.saveCustomer(customer);
    }

    @DeleteMapping("/customers/{id}")
    @PreAuthorize("hasRole('ADVISOR')")
    public void deleteCustomer(@PathVariable Long id) {
        customerService.deleteCustomer(id);
    }
}
