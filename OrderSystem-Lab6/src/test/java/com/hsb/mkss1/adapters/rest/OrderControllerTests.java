package com.hsb.mkss1.adapters.rest;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hsb.mkss1.adapters.persistence.InMemoryOrderRepository;
import com.hsb.mkss1.usecases.OrderInteractor;
import com.hsb.mkss1.usecases.input.OrderInputBoundary;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * HTTP-level tests of the REST controller + error handling. The controller runs with the REAL use case
 * (OrderInteractor) on an in-memory repository, so complete request flows can be tested without a database.
 * Every test creates its own orders (the context, and thus the repository, is shared between tests).
 */
@WebMvcTest(OrderController.class)
@Import(OrderControllerTests.TestConfig.class)
class OrderControllerTests {

    @TestConfiguration
    static class TestConfig {
        @Bean
        OrderInputBoundary orderInputBoundary() {
            return new OrderInteractor(new InMemoryOrderRepository());
        }
    }

    @Autowired
    private MockMvc mockMvc;

    // ----------------------------------------------------------------- helpers

    private long createOrder(String customer) throws Exception {
        String json = mockMvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON)
                .content("{\"customerName\":\"" + customer + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private long addLineItem(long orderId, String name, int price, int quantity) throws Exception {
        String json = mockMvc.perform(post("/orders/{id}/line-items", orderId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\",\"unitPriceInCents\":" + price + ",\"quantity\":" + quantity + "}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    // ------------------------------------------------------------------ orders

    @Test
    void createOrderReturns201WithLocationAndEmptyOrder() throws Exception {
        mockMvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON).content("{\"customerName\":\"Alice\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/orders/")))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.customerName").value("Alice"))
                .andExpect(jsonPath("$.status").value("EMPTY"))
                .andExpect(jsonPath("$.lineItems", hasSize(0)))
                .andExpect(jsonPath("$.checkoutAt").doesNotExist());
    }

    @Test
    void createOrderWithBlankCustomerReturns400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON).content("{\"customerName\":\"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors[0].field").value("customerName"));
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        mockMvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void getAllOrdersContainsCreatedOrder() throws Exception {
        long id = createOrder("Carol");
        mockMvc.perform(get("/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + id + ")].customerName").value("Carol"));
    }

    @Test
    void getUnknownOrderReturns404ProblemDetail() throws Exception {
        mockMvc.perform(get("/orders/{id}", 987654))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Resource not found"))
                .andExpect(jsonPath("$.detail").value("Order with id 987654 not found."));
    }

    @Test
    void nonNumericOrderIdReturns400() throws Exception {
        mockMvc.perform(get("/orders/{id}", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("orderId")));
    }

    @Test
    void deleteOrderReturns204ThenOrderIsGone() throws Exception {
        long id = createOrder("Dave");
        addLineItem(id, "Pen", 100, 1);
        mockMvc.perform(delete("/orders/{id}", id)).andExpect(status().isNoContent());
        mockMvc.perform(get("/orders/{id}", id)).andExpect(status().isNotFound());
        mockMvc.perform(delete("/orders/{id}", id)).andExpect(status().isNotFound());
    }

    // -------------------------------------------------------------- line items

    @Test
    void addLineItemReturns201AndOrderBecomesInPreparation() throws Exception {
        long orderId = createOrder("Erin");
        mockMvc.perform(post("/orders/{id}/line-items", orderId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Espresso machine\",\"unitPriceInCents\":14999,\"quantity\":2}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/orders/" + orderId + "/line-items/")))
                .andExpect(jsonPath("$.name").value("Espresso machine"))
                .andExpect(jsonPath("$.totalPriceInCents").value(29998));
        mockMvc.perform(get("/orders/{id}", orderId))
                .andExpect(jsonPath("$.status").value("IN_PREPARATION"))
                .andExpect(jsonPath("$.totalPriceInCents").value(29998))
                .andExpect(jsonPath("$.lineItems", hasSize(1)));
    }

    @Test
    void addLineItemWithInvalidValuesReturns400() throws Exception {
        long orderId = createOrder("Frank");
        mockMvc.perform(post("/orders/{id}/line-items", orderId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"\",\"unitPriceInCents\":-5,\"quantity\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasSize(3)));
        mockMvc.perform(post("/orders/{id}/line-items", orderId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Pen\"}")) // price and quantity missing
                .andExpect(status().isBadRequest());
    }

    @Test
    void addLineItemToUnknownOrderReturns404() throws Exception {
        mockMvc.perform(post("/orders/{id}/line-items", 987654).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Pen\",\"unitPriceInCents\":100,\"quantity\":1}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getLineItemsAndSingleLineItem() throws Exception {
        long orderId = createOrder("Grace");
        long itemId = addLineItem(orderId, "Pen", 150, 2);
        addLineItem(orderId, "Book", 500, 1);
        mockMvc.perform(get("/orders/{id}/line-items", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
        mockMvc.perform(get("/orders/{id}/line-items/{itemId}", orderId, itemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Pen"));
    }

    @Test
    void unknownLineItemOrOrderReturns404() throws Exception {
        long orderId = createOrder("Heidi");
        mockMvc.perform(get("/orders/{id}/line-items/{itemId}", orderId, 987654))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail", containsString("987654")));
        mockMvc.perform(get("/orders/{id}/line-items", 987654)).andExpect(status().isNotFound());
        mockMvc.perform(delete("/orders/{id}/line-items/{itemId}", orderId, 987654)).andExpect(status().isNotFound());
    }

    @Test
    void removeLastLineItemMakesOrderEmptyAgain() throws Exception {
        long orderId = createOrder("Ivan");
        long itemId = addLineItem(orderId, "Pen", 100, 1);
        mockMvc.perform(delete("/orders/{id}/line-items/{itemId}", orderId, itemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EMPTY"))
                .andExpect(jsonPath("$.lineItems", hasSize(0)));
    }

    // ---------------------------------------------------------------- purchase

    @Test
    void purchaseCommitsOrderAndSetsCheckoutDate() throws Exception {
        long orderId = createOrder("Judy");
        addLineItem(orderId, "Pen", 100, 1);
        mockMvc.perform(post("/orders/{id}/purchase", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMMITTED"))
                .andExpect(jsonPath("$.checkoutAt", notNullValue()));
    }

    @Test
    void purchaseAcceptsOptionalFutureDetailsInBody() throws Exception {
        long orderId = createOrder("Karl");
        addLineItem(orderId, "Pen", 100, 1);
        mockMvc.perform(post("/orders/{id}/purchase", orderId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"paymentMethod\":\"CREDIT_CARD\",\"deliveryService\":\"DHL\",\"couponCode\":\"WINTER10\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMMITTED"));
    }

    @Test
    void purchaseOfEmptyOrderReturns409() throws Exception {
        long orderId = createOrder("Laura");
        mockMvc.perform(post("/orders/{id}/purchase", orderId))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail", containsString("empty")));
    }

    @Test
    void purchaseTwiceReturns409() throws Exception {
        long orderId = createOrder("Mallory");
        addLineItem(orderId, "Pen", 100, 1);
        mockMvc.perform(post("/orders/{id}/purchase", orderId)).andExpect(status().isOk());
        mockMvc.perform(post("/orders/{id}/purchase", orderId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("already been purchased")));
    }

    @Test
    void purchaseOfUnknownOrderReturns404() throws Exception {
        mockMvc.perform(post("/orders/{id}/purchase", 987654)).andExpect(status().isNotFound());
    }

    @Test
    void committedOrderCannotBeChanged() throws Exception {
        long orderId = createOrder("Niaj");
        long itemId = addLineItem(orderId, "Pen", 100, 1);
        mockMvc.perform(post("/orders/{id}/purchase", orderId)).andExpect(status().isOk());
        mockMvc.perform(post("/orders/{id}/line-items", orderId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Book\",\"unitPriceInCents\":100,\"quantity\":1}"))
                .andExpect(status().isConflict());
        mockMvc.perform(delete("/orders/{id}/line-items/{itemId}", orderId, itemId)).andExpect(status().isConflict());
    }
}
