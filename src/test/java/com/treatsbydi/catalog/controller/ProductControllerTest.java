package com.treatsbydi.catalog.controller;

import com.treatsbydi.catalog.dto.ProductResponse;
import com.treatsbydi.catalog.exception.GlobalExceptionHandler;
import com.treatsbydi.catalog.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
@Import(GlobalExceptionHandler.class)
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProductService productService;

    @Test
    void listProducts_returns200WithArrayAndTwoDecimalPriceText() throws Exception {
        ProductResponse p = new ProductResponse(1L, "Granola s orasima", "desc", new BigDecimal("13.00"), 500, true);
        when(productService.listAvailableProducts()).thenReturn(List.of(p));

        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"price\":13.00")))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Granola s orasima"))
                .andExpect(jsonPath("$[0].description").value("desc"))
                .andExpect(jsonPath("$[0].packageWeight").value(500))
                .andExpect(jsonPath("$[0].available").value(true));
    }

    @Test
    void getProductById_returns200ForAvailable() throws Exception {
        ProductResponse p = new ProductResponse(1L, "Granola s orasima", "desc", new BigDecimal("13.00"), 500, true);
        when(productService.getAvailableProductById(1L)).thenReturn(p);

        mockMvc.perform(get("/api/v1/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void getProductById_returns400ForInvalidId() throws Exception {
        mockMvc.perform(get("/api/v1/products/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").exists())
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.path").value("/api/v1/products/abc"))
                .andExpect(jsonPath("$.errors").isArray());
    }

    @Test
    void getProductById_returns404WhenNotFound() throws Exception {
        when(productService.getAvailableProductById(999999L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found."));

        mockMvc.perform(get("/api/v1/products/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").exists())
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.path").value("/api/v1/products/999999"))
                .andExpect(jsonPath("$.errors").isArray());
    }
}
