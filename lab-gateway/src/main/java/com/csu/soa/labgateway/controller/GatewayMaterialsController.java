package com.csu.soa.labgateway.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/materials")
public class GatewayMaterialsController {

    private final RestTemplate restTemplate;

    @Value("${services.materials.base-url:http://127.0.0.1:8082}")
    private String materialServiceUrl;

    public GatewayMaterialsController(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @GetMapping
    public ResponseEntity<Object> listMaterials() {
        return forward(HttpMethod.GET, "/materials", null);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Object> getMaterial(@PathVariable("id") Long id) {
        return forward(HttpMethod.GET, "/materials/" + id, null);
    }

    @PostMapping
    public ResponseEntity<Object> createMaterial(@RequestBody Object payload) {
        return forward(HttpMethod.POST, "/materials", payload);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Object> updateMaterial(@PathVariable("id") Long id, @RequestBody Object payload) {
        return forward(HttpMethod.PUT, "/materials/" + id, payload);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Object> deleteMaterial(@PathVariable("id") Long id) {
        return forward(HttpMethod.DELETE, "/materials/" + id, null);
    }

    private ResponseEntity<Object> forward(HttpMethod method, String path, Object body) {
        try {
            HttpEntity<Object> entity = body == null ? HttpEntity.EMPTY : new HttpEntity<>(body);
            ResponseEntity<Object> response =
                    restTemplate.exchange(materialServiceUrl + path, method, entity, Object.class);
            return ResponseEntity.status(response.getStatusCode()).body(response.getBody());
        } catch (HttpStatusCodeException ex) {
            return ResponseEntity.status(ex.getStatusCode()).body(ex.getResponseBodyAsString());
        }
    }
}
