package com.elasticsearch.seachfilter.repository.mongo;


import com.elasticsearch.seachfilter.entity.Product;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MongoProductRepository extends MongoRepository<Product, String> {

    List<Product> findByCategory(String category);
    List<Product> findByBrand(String brand);
    List<Product> findByPriceLessThanEqual(Double price);
}
