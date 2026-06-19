package com.elasticsearch.seachfilter.controller;

import com.elasticsearch.seachfilter.document.ProductDocument;
import com.elasticsearch.seachfilter.entity.Product;
import com.elasticsearch.seachfilter.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService service;

    // POST /api/products — create (saves to MongoDB + ES)
    @PostMapping
    public ResponseEntity<Product> create(@RequestBody Product product) {
        return ResponseEntity.ok(service.create(product));
    }

    // GET /api/products — get all from MongoDB
    @GetMapping
    public ResponseEntity<List<Product>> getAll() {
        return ResponseEntity.ok(service.getAll());
    }

    // GET /api/products/{id} — get by ID from MongoDB
    @GetMapping("/{id}")
    public ResponseEntity<Product> getById(@PathVariable String id) {
        return service.getById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // PUT /api/products/{id} — update (MongoDB + ES)
    @PutMapping("/{id}")
    public ResponseEntity<Product> update(@PathVariable String id,
                                          @RequestBody Product product) {
        return ResponseEntity.ok(service.update(id, product));
    }

    // DELETE /api/products/{id} — delete from MongoDB + ES
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    // SEARCH (Elasticsearch only)

    // GET /api/products/search?q=nike
    // Hits Elasticsearch ONLY — MongoDB not touched
    @GetMapping("/search")
    public ResponseEntity<List<ProductDocument>> search(@RequestParam String q) {
        return ResponseEntity.ok(service.search(q));
    }

    // GET /api/products/filter/category/footwear
    @GetMapping("/filter/category/{category}")
    public ResponseEntity<List<ProductDocument>> byCategory(@PathVariable String category) {
        return ResponseEntity.ok(service.filterByCategory(category));
    }

    // GET /api/products/filter/price?max=5000
    @GetMapping("/filter/price")
    public ResponseEntity<List<ProductDocument>> byMaxPrice(@RequestParam Double max) {
        return ResponseEntity.ok(service.filterByMaxPrice(max));
    }

    // GET /api/products/filter?category=footwear&max=5000
    @GetMapping("/filter")
    public ResponseEntity<List<ProductDocument>> filter(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Double max) {
        if (category != null && max != null) {
            return ResponseEntity.ok(service.filterByCategoryAndPrice(category, max));
        } else if (category != null) {
            return ResponseEntity.ok(service.filterByCategory(category));
        } else if (max != null) {
            return ResponseEntity.ok(service.filterByMaxPrice(max));
        }
        return ResponseEntity.ok(List.of());
    }

    // GET /api/products/advanced?q=nike&category=footwear&min=1000&max=6000
    @GetMapping("/advanced")
    public ResponseEntity<List<ProductDocument>> advanced(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Double min,
            @RequestParam(required = false) Double max) {
        return ResponseEntity.ok(service.advancedSearch(q, category, min, max));
    }

    // SYNC & HEALTH

    // POST /api/products/sync — bulk sync MongoDB → ES
    @PostMapping("/sync")
    public ResponseEntity<String> sync() {
        return ResponseEntity.ok(service.bulkSync());
    }

    // GET /api/products/health — check counts in both
    @GetMapping("/health")
    public ResponseEntity<Map<String, Long>> health() {
        return ResponseEntity.ok(Map.of(
                "mongodb_count", service.mongoCount(),
                "elasticsearch_count", service.esCount()
        ));
    }
}
