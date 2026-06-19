package com.elasticsearch.seachfilter.service;

import com.elasticsearch.seachfilter.document.ProductDocument;
import com.elasticsearch.seachfilter.entity.Product;
import com.elasticsearch.seachfilter.repository.es.ESProductRepository;
import com.elasticsearch.seachfilter.repository.mongo.MongoProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.query.Criteria;
import org.springframework.data.elasticsearch.core.query.CriteriaQuery;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {


    private final MongoProductRepository mongoRepo;
    private final ESProductRepository esRepo;
    private final ElasticsearchOperations esOps;


    public Product create(Product product) {
        product.setCreatedAt(LocalDate.now());
        product.setUpdatedAt(LocalDate.now());
        Product saved = mongoRepo.save(product);
        log.debug("Saved to MongoDB: {}", saved.getId());
        esRepo.save(toEsDocument(saved));
        log.debug("Synced to Elasticsearch: {}", saved.getId());
        return saved;
    }

    public Product update(String id, Product updated) {
        // Find in MongoDB first
        Product existing = mongoRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found: " + id));

        // Update fields
        existing.setName(updated.getName());
        existing.setBrand(updated.getBrand());
        existing.setCategory(updated.getCategory());
        existing.setPrice(updated.getPrice());
        existing.setDescription(updated.getDescription());
        existing.setStock(updated.getStock());
        existing.setUpdatedAt(LocalDate.now());

        // Step 1: Save updated to MongoDB
        Product saved = mongoRepo.save(existing);
        log.debug("Updated in MongoDB: {}", saved.getId());

        // Step 2: Re-sync to Elasticsearch (save with same ID = upsert)
        esRepo.save(toEsDocument(saved));
        log.debug("Re-synced to Elasticsearch: {}", saved.getId());

        return saved;
    }

    public void delete(String id) {
        // Step 1: Delete from MongoDB
        mongoRepo.deleteById(id);
        log.debug("Deleted from MongoDB: {}", id);
        // Step 2: Delete from Elasticsearch
        esRepo.deleteById(id);
        log.debug("Deleted from Elasticsearch: {}", id);
    }

    public Optional<Product> getById(String id) {
        return mongoRepo.findById(id);
    }

    public List<Product> getAll() {
        return mongoRepo.findAll();
    }


    public List<ProductDocument> search(String keyword) {
        log.debug("Searching ES for: {}", keyword);
        // MongoDB is NOT called here
        return esRepo.fullTextSearch(keyword);
    }

    // FILTER by category — hits Elasticsearch only
    public List<ProductDocument> filterByCategory(String category) {
        return esRepo.findByCategory(category);
    }

    // FILTER by max price — hits Elasticsearch only
    public List<ProductDocument> filterByMaxPrice(Double maxPrice) {
        return esRepo.findByPriceLessThanEqual(maxPrice);
    }

    // FILTER by category AND max price
    public List<ProductDocument> filterByCategoryAndPrice(String category, Double maxPrice) {
        return esRepo.findByCategoryAndPriceLessThanEqual(category, maxPrice);
    }

    // ADVANCED SEARCH with multiple criteria
    public List<ProductDocument> advancedSearch(String keyword, String category, Double minPrice, Double maxPrice) {
        Criteria criteria = new Criteria();

        if (keyword != null && !keyword.isEmpty()) {
            criteria = criteria.and("name").matches(keyword);
        }
        if (category != null && !category.isEmpty()) {
            criteria = criteria.and("category").is(category);
        }
        if (minPrice != null) {
            criteria = criteria.and("price").greaterThanEqual(minPrice);
        }
        if (maxPrice != null) {
            criteria = criteria.and("price").lessThanEqual(maxPrice);
        }

        CriteriaQuery query = new CriteriaQuery(criteria);
        return esOps.search(query, ProductDocument.class)
                    .stream()
                    .map(SearchHit::getContent)
                    .toList();
    }

    // COUNT in Elasticsearch
    public long esCount() {
        return esRepo.count();
    }

    // COUNT in MongoDB
    public long mongoCount() {
        return mongoRepo.count();
    }

    public String bulkSync() {
        List<Product> allProducts = mongoRepo.findAll();
        log.info(" Starting bulk sync: {} products", allProducts.size());

        esRepo.deleteAll();  // clear ES index first

        List<ProductDocument> esDocs = allProducts.stream()
                .map(this::toEsDocument)
                .toList();

        esRepo.saveAll(esDocs);
        log.info("Bulk sync complete: {} products synced to ES", esDocs.size());

        return "Synced " + esDocs.size() + " products from MongoDB to Elasticsearch";
    }

    // MAPPER — converts MongoDB Product → ES ProductDocument
    // Same ID is used in both → this is the link between them
    private ProductDocument toEsDocument(Product p) {
        return ProductDocument.builder()
                .id(p.getId())
                .name(p.getName())
                .brand(p.getBrand())
                .category(p.getCategory())
                .price(p.getPrice())
                .description(p.getDescription())
                .stock(p.getStock())
                .createdAt(p.getCreatedAt())
                .build();
    }
}
