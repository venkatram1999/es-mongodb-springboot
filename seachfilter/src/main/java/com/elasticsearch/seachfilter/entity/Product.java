package com.elasticsearch.seachfilter.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "products")
public class Product {

    @Id
    private String id;
    private String name;
    private String brand;
    private String category;
    private Double price;
    private String description;
    private Integer stock;
    private LocalDate createdAt;   // ✅ changed from LocalDateTime to LocalDate
    private LocalDate updatedAt;   // ✅ changed from LocalDateTime to LocalDate
}