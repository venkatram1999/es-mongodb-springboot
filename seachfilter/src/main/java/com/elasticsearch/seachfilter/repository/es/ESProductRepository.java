package com.elasticsearch.seachfilter.repository.es;

import com.elasticsearch.seachfilter.document.ProductDocument;
import org.springframework.data.elasticsearch.annotations.Query;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ESProductRepository extends ElasticsearchRepository<ProductDocument, String> {

    // Spring auto-generates this — filter by category (exact match)
    List<ProductDocument> findByCategory(String category);

    // Filter by brand (exact match)
    List<ProductDocument> findByBrand(String brand);

    // Price filter
    List<ProductDocument> findByPriceLessThanEqual(Double price);

    // Category + price filter
    List<ProductDocument> findByCategoryAndPriceLessThanEqual(String category, Double price);

    // Custom ES full-text query with fuzzy matching (handles typos!)
    @Query("""
        {
          "multi_match": {
            "query": "?0",
            "fields": ["name^3", "description", "brand"],
            "fuzziness": "AUTO"
          }
        }
        """)
    List<ProductDocument> fullTextSearch(String keyword);
}
