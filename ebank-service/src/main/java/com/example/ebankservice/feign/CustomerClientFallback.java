package com.example.ebankservice.feign;

import com.example.ebankservice.model.Customer;
import org.springframework.stereotype.Component;

@Component
public class CustomerClientFallback implements CustomerRestClient {
    public static final String UNAVAILABLE = "Non disponible";

    @Override
    public Customer getCustomerById(Long id, String authorization) {
        return new Customer(id, UNAVAILABLE, UNAVAILABLE, null);
    }
}
