package com.hsb.mkss1.config;

import com.hsb.mkss1.entities.OrderRepository;
import com.hsb.mkss1.usecases.OrderInteractor;
import com.hsb.mkss1.usecases.input.OrderInputBoundary;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wiring (outermost ring): the use case classes are framework-free, so they are registered as Spring beans here
 * instead of being annotated themselves. Spring injects the JPA adapter as the OrderRepository.
 */
@Configuration
public class OrderSystemConfig {

    @Bean
    public OrderInputBoundary orderInputBoundary(OrderRepository orderRepository) {
        return new OrderInteractor(orderRepository);
    }
}
