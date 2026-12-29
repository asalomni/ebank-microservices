package com.example.customerservice;

import com.example.customerservice.entities.Customer;
import com.example.customerservice.service.CustomerService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class CustomerServiceApplication {

    public static void main(String[] args) {

        SpringApplication.run(CustomerServiceApplication.class, args);
    }
    @Bean
    CommandLineRunner commandLineRunner(CustomerService customerService){
        // Same IDs as in keycloak/ebank-realm.json
        return args -> {
            customerService.saveCustomer(Customer.builder().name("Mohamed").email("client1@example.com")
                    .ownerId("11111111-1111-1111-1111-111111111111").build());
            customerService.saveCustomer(Customer.builder().name("Imane").email("client2@example.com")
                    .ownerId("22222222-2222-2222-2222-222222222222").build());
            customerService.saveCustomer(Customer.builder().name("Yassine").email("yassine@example.com").build());
        };
    }

}
