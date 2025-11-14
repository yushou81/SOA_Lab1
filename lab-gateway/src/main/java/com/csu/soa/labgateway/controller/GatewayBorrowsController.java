package com.csu.soa.labgateway.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

@RestController
@RequestMapping("/borrows")
public class GatewayBorrowsController {

    private final RestTemplate restTemplate;

    @Value("${services.borrows.base-url:http://127.0.0.1:8081}")
    private String borrowServiceUrl;

    public GatewayBorrowsController(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @GetMapping
    public ResponseEntity<Object> listBorrows() {
        return forward(HttpMethod.GET, "/borrows", null);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Object> getBorrow(@PathVariable("id") Long id) {
        return forward(HttpMethod.GET, "/borrows/" + id, null);
    }

    @PostMapping
    public ResponseEntity<Object> createBorrow(@RequestBody Object payload) {
        return forward(HttpMethod.POST, "/borrows", payload);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Object> updateBorrow(@PathVariable("id") Long id, @RequestBody Object payload) {
        return forward(HttpMethod.PUT, "/borrows/" + id, payload);
    }

    private ResponseEntity<Object> forward(HttpMethod method, String path, Object body) {
        try {
            HttpEntity<Object> entity = body == null ? HttpEntity.EMPTY : new HttpEntity<>(body);
            ResponseEntity<Object> response =
                    restTemplate.exchange(borrowServiceUrl + path, method, entity, Object.class);
            return ResponseEntity.status(response.getStatusCode()).body(response.getBody());
        } catch (HttpStatusCodeException ex) {
            return ResponseEntity.status(ex.getStatusCode()).body(ex.getResponseBodyAsString());
        }
    }
}
