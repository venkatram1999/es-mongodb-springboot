package com.elasticsearch.seachfilter.config;

import com.elasticsearch.seachfilter.entity.Product;
import com.elasticsearch.seachfilter.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements ApplicationRunner {

    private final ProductService productService;

    @Override
    public void run(ApplicationArguments args) {

        // Only seed if empty
        if (productService.mongoCount() > 0) {
            log.info("Data already exists. Skipping seed. MongoDB: {}, ES: {}",
                    productService.mongoCount(), productService.esCount());

            // If ES is out of sync, fix it
            if (productService.esCount() != productService.mongoCount()) {
                log.warn("ES out of sync! Running bulk sync...");
                productService.bulkSync();
            }
            return;
        }

        log.info("Seeding dummy data into MongoDB + Elasticsearch...");

        List<Product> dummyProducts = List.of(

            // Footwear
            Product.builder().name("Nike Air Max 270").brand("Nike")
                .category("footwear").price(8999.0)
                .description("Lightweight running shoes with large air unit")
                .stock(50).build(),

            Product.builder().name("Adidas Ultraboost 22").brand("Adidas")
                .category("footwear").price(12999.0)
                .description("Premium running shoes with boost cushioning")
                .stock(30).build(),

            Product.builder().name("Puma RS-X Sneakers").brand("Puma")
                .category("footwear").price(6999.0)
                .description("Retro running shoes with thick sole")
                .stock(40).build(),

            Product.builder().name("Reebok Classic Leather").brand("Reebok")
                .category("footwear").price(4999.0)
                .description("Classic leather sneakers for everyday wear")
                .stock(60).build(),

            // Electronics
            Product.builder().name("Sony WH-1000XM5 Headphones").brand("Sony")
                .category("electronics").price(29999.0)
                .description("Industry leading noise cancelling wireless headphones")
                .stock(20).build(),

            Product.builder().name("Samsung Galaxy Buds Pro").brand("Samsung")
                .category("electronics").price(11999.0)
                .description("True wireless earbuds with active noise cancellation")
                .stock(35).build(),

            Product.builder().name("Apple AirPods Pro").brand("Apple")
                .category("electronics").price(24999.0)
                .description("Active noise cancellation earbuds with transparency mode")
                .stock(25).build(),

            // Sports
            Product.builder().name("SG Cricket Bat English Willow").brand("SG")
                .category("sports").price(3499.0)
                .description("English willow cricket bat for professional players")
                .stock(15).build(),

            Product.builder().name("Nivia Football Size 5").brand("Nivia")
                .category("sports").price(899.0)
                .description("Standard size football for outdoor play")
                .stock(100).build(),

            // Fitness
            Product.builder().name("Boldfit Yoga Mat 6mm").brand("Boldfit")
                .category("fitness").price(799.0)
                .description("Anti-slip yoga mat with carrying strap")
                .stock(200).build(),

            Product.builder().name("Lifelong Resistance Bands Set").brand("Lifelong")
                .category("fitness").price(599.0)
                .description("Set of 5 resistance bands for home workout")
                .stock(150).build()
        );

        // Save each product — automatically syncs to ES via service
        dummyProducts.forEach(productService::create);

        log.info("Seeded {} products into MongoDB + Elasticsearch!", dummyProducts.size());
        log.info("MongoDB count: {}, ES count: {}",
                productService.mongoCount(), productService.esCount());
    }
}
