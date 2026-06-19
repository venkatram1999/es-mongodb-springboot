# Spring Boot + Elasticsearch + MongoDB

A sample Spring Boot project that syncs **MongoDB** and **Elasticsearch** together.
MongoDB stores your data. Elasticsearch makes it searchable — fast.

---

## Table of Contents

- [What is Elasticsearch](#what-is-elasticsearch)
- [Key Concepts Explained with Products](#key-concepts-explained-with-products)
- [Tech Stack](#tech-stack)
- [Elasticsearch Local Setup](#elasticsearch-local-setup)
- [Spring Boot Configuration](#spring-boot-configuration)
- [Project Structure](#project-structure)
- [API Guide with Real Responses](#api-guide-with-real-responses)
- [Elasticsearch Direct Queries](#elasticsearch-direct-queries)
- [Data Notes](#data-notes)
- [Common Errors and Fixes](#common-errors-and-fixes)

---

## What is Elasticsearch

Think of it like this — you have a shop with 10,000 products in MongoDB.
A customer types **"running shoes"** in the search box.

- **MongoDB** would scan all 10,000 products one by one — slow
- **Elasticsearch** looks up a pre-built word map — finds results in milliseconds

Elasticsearch is not a replacement for MongoDB. It is a **search layer on top of it**.

```
MongoDB       = your actual database   → stores everything
Elasticsearch = your search engine     → makes searching fast
```

---

## Key Concepts Explained with Products

### 1. Index

An index is like a **folder** that holds all your products.

In this project we have one index called `products`.
Every product you save goes into this index.

```
ES Index: "products"
  ├── Nike Air Max 270
  ├── Adidas Ultraboost 22
  ├── Sony WH-1000XM5 Headphones
  └── ... 10 products total
```

### 2. Document

Each product is one **document** inside the index.
A document is just a JSON object with an `_id`.

Example — this is one document in the `products` index:
```json
{
  "_id": "6a34cbc0742fe320ed6a99dd",
  "name": "Nike Air Max 270",
  "brand": "Nike",
  "category": "footwear",
  "price": 8999,
  "description": "Lightweight running shoes with large air unit",
  "stock": 50,
  "createdAt": "2026-06-19"
}
```

The same `_id` is used in MongoDB too — that is how they stay linked.

### 3. Mapping (Field Types)

Mapping tells Elasticsearch what each field means and how to store it.

In our `ProductDocument.java`:

```java
@Field(type = FieldType.Text, analyzer = "standard")
private String name;          // full-text searchable

@Field(type = FieldType.Keyword)
private String category;      // exact match only

@Field(type = FieldType.Double)
private Double price;         // number for range filter
```

**`text`** — ES breaks it into words. `"Nike Air Max 270"` becomes `["nike", "air", "max", "270"]`.
You can search any of those words and find this product.

**`keyword`** — stored exactly as-is. `"footwear"` stays `"footwear"`.
Used for category filters — you must type the exact word.

### 4. Inverted Index (How Search Works)

When you save `"Nike Air Max 270"` to ES, it builds this map internally:

```
Word       → Products containing it
"nike"     → [Nike Air Max 270]
"air"      → [Nike Air Max 270]
"max"      → [Nike Air Max 270]
"running"  → [Adidas Ultraboost 22, Puma RS-X Sneakers, Nike Air Max 270]
"shoes"    → [Adidas Ultraboost 22, Puma RS-X Sneakers, Nike Air Max 270]
```

When you search `"running"` — ES looks up that word in the map instantly.
No scanning. That is why it is so fast.

**Proof from our test:**

Search for `running` → returns 3 products that have "running" anywhere in name or description:
```
GET http://localhost:8080/api/products/search?q=running
```
```json
[
  { "name": "Adidas Ultraboost 22",  "description": "Premium running shoes with boost cushioning" },
  { "name": "Puma RS-X Sneakers",    "description": "Retro running shoes with thick sole"         },
  { "name": "Nike Air Max 270",      "description": "Lightweight running shoes with large air unit"}
]
```

### 5. Fuzzy Search (Typo Tolerance)

Even if you type the wrong spelling, ES still finds the right product.

**Proof from our test:**

Typed `nikee` (wrong spelling) — still found Nike:
```
GET http://localhost:8080/api/products/search?q=nikee
```
```json
[
  { "name": "Nike Air Max 270", "brand": "Nike", "price": 8999 }
]
```

This is called **fuzziness** — ES automatically handles spelling mistakes.

### 6. Shards

A shard is how ES splits data across machines.

Imagine your index is a big notebook. You tear it into 3 parts and give each part to a different person.
When someone asks a question — all 3 people search at the same time and give you answers.
That is a shard — it makes search parallel and fast.

```
For local development (1 machine only):
@Setting(shards = 1, replicas = 0)   ← 1 shard, no copies needed

For production (3 machines):
@Setting(shards = 3, replicas = 1)   ← 3 shards + 1 backup copy each
```

We use `shards = 1` here because we are running on a single laptop.
Splitting into 3 shards on the same machine gives no benefit — it just wastes memory.

### 7. MongoDB vs Elasticsearch in this project

| What you do | Who handles it | Why |
|---|---|---|
| Save a new product | MongoDB + ES both | MongoDB stores it, ES indexes it |
| Search by keyword | Elasticsearch only | Fast full-text search |
| Filter by category | Elasticsearch only | Instant keyword filter |
| Get product by ID | MongoDB | Fetch full data from source |
| Delete a product | MongoDB + ES both | Remove from both stores |

---

## Tech Stack

| Component | Version |
|---|---|
| Java | 17+ |
| Spring Boot | 4.1.0 |
| Spring Data Elasticsearch | 6.1.0 |
| Spring Data MongoDB | included |
| Elasticsearch | 9.4.2 |
| MongoDB | Local installation |
| Lombok | Latest |

---

## Elasticsearch Local Setup

### Step 1 — Download and Extract

Download Elasticsearch 9.4.2 ZIP from [elastic.co](https://www.elastic.co/downloads/elasticsearch)

Extract to:
```
C:\elasticsearch-9.4.2-windows-x86_64\elasticsearch-9.4.2\
```

### Step 2 — Config Folder Structure

```
config/
  ├── elasticsearch.yml       ← EDIT THIS
  ├── jvm.options             ← DO NOT TOUCH
  ├── log4j2.properties       ← DO NOT TOUCH
  └── jvm.options.d/
        └── memory.options    ← CREATE THIS
```

### Step 3 — Edit `elasticsearch.yml`

Open `config/elasticsearch.yml` and replace all content with:

```yaml
cluster.name: my-local-cluster
node.name: node-1
network.host: localhost
http.port: 9200
discovery.type: single-node
xpack.security.enabled: false
xpack.security.http.ssl.enabled: false
xpack.security.transport.ssl.enabled: false
xpack.security.enrollment.enabled: false
```

### Step 4 — Create `memory.options`

Do NOT edit `jvm.options`. Create a new file instead:
```
config/jvm.options.d/memory.options
```

Paste only these 2 lines:
```
-Xms512m
-Xmx512m
```

### Step 5 — Start Elasticsearch

```bash
# Windows
bin\elasticsearch.bat
```

Keep this CMD window open — closing it stops Elasticsearch.

### Step 6 — Verify

Open browser → `http://localhost:9200`

```json
{
  "name": "node-1",
  "cluster_name": "my-local-cluster",
  "version": { "number": "9.4.2" },
  "tagline": "You Know, for Search"
}
```

---

## Spring Boot Configuration

### `application.yml`

```yaml
server:
  port: 8080

spring:
  data:
    mongodb:
      host: localhost
      port: 27017
      database: esdemo

  elasticsearch:
    uris: localhost:9200        # NO http:// — just host:port
    connection-timeout: 5s
    socket-timeout: 30s

logging:
  level:
    org.springframework.data.elasticsearch: DEBUG
```

> ⚠️ Use `localhost:9200` not `http://localhost:9200` — the `connectedTo()` method does not accept `http://` and will throw `No such host is known (http)` error.

### `ElasticsearchConfig.java`

```java
@Configuration
public class ElasticsearchConfig extends ElasticsearchConfiguration {

    @Value("${spring.elasticsearch.uris}")
    private String elasticsearchUri;

    @Override
    public ClientConfiguration clientConfiguration() {
        return ClientConfiguration.builder()
                .connectedTo(elasticsearchUri)   // reads "localhost:9200" from yaml
                .withConnectTimeout(5000)
                .withSocketTimeout(30000)
                .build();
    }
}
```

---

## Project Structure

```
src/main/java/com/elasticsearch/seachfilter/
  ├── config/
  │   ├── ElasticsearchConfig.java   ← connects to ES
  │   └── DataSeeder.java            ← loads 11 products on startup
  ├── entity/
  │   └── Product.java               ← MongoDB model
  ├── document/
  │   └── ProductDocument.java       ← Elasticsearch model
  ├── repository/
  │   ├── mongo/MongoProductRepository   ← MongoDB queries
  │   └── es/ESProductRepository         ← ES search queries
  ├── service/
  │   └── ProductService.java        ← syncs both, handles all logic
  └── controller/
      └── ProductController.java     ← REST API endpoints
```

---

## API Guide with Real Responses

**Base URL:** `http://localhost:8080`

---

### Health Check

Shows count in both MongoDB and Elasticsearch. Both should match.

```
GET http://localhost:8080/api/products/health
```
```json
{
  "mongodb_count": 11,
  "elasticsearch_count": 11
}
```

---

### Get All Products (from MongoDB)

```
GET http://localhost:8080/api/products
```
```json
[
  {
    "id": "6a34cbc0742fe320ed6a99dd",
    "name": "Nike Air Max 270",
    "brand": "Nike",
    "category": "footwear",
    "price": 8999,
    "description": "Lightweight running shoes with large air unit",
    "stock": 50,
    "createdAt": "2026-06-19",
    "updatedAt": "2026-06-19"
  },
  {
    "id": "6a34cbc1742fe320ed6a99de",
    "name": "Adidas Ultraboost 22",
    "brand": "Adidas",
    "category": "footwear",
    "price": 12999,
    "description": "Premium running shoes with boost cushioning",
    "stock": 30,
    "createdAt": "2026-06-19",
    "updatedAt": "2026-06-19"
  }
  // ... 11 products total
]
```

---

### Search by Keyword (Elasticsearch only)

```
GET http://localhost:8080/api/products/search?q=nike
```
```json
[
  {
    "id": "6a34cbc0742fe320ed6a99dd",
    "name": "Nike Air Max 270",
    "brand": "Nike",
    "category": "footwear",
    "price": 8999,
    "description": "Lightweight running shoes with large air unit",
    "stock": 50,
    "createdAt": "2026-06-19"
  }
]
```

```
GET http://localhost:8080/api/products/search?q=headphone
```
```json
[
  {
    "id": "6a34cbc3742fe320ed6a99e1",
    "name": "Sony WH-1000XM5 Headphones",
    "brand": "Sony",
    "category": "electronics",
    "price": 29999,
    "description": "Industry leading noise cancelling wireless headphones",
    "stock": 20,
    "createdAt": "2026-06-19"
  }
]
```

```
GET http://localhost:8080/api/products/search?q=running
```
```json
[
  { "name": "Adidas Ultraboost 22", "price": 12999 },
  { "name": "Puma RS-X Sneakers",   "price": 6999  },
  { "name": "Nike Air Max 270",     "price": 8999  }
]
```

**Typo tolerance — searched `nikee` and still found Nike:**
```
GET http://localhost:8080/api/products/search?q=nikee
```
```json
[
  { "name": "Nike Air Max 270", "brand": "Nike", "price": 8999 }
]
```

---

### Filter by Category (Elasticsearch only)

```
GET http://localhost:8080/api/products/filter/category/footwear
```
```json
[
  { "name": "Nike Air Max 270",    "brand": "Nike",   "price": 8999  },
  { "name": "Adidas Ultraboost 22","brand": "Adidas", "price": 12999 },
  { "name": "Puma RS-X Sneakers",  "brand": "Puma",   "price": 6999  },
  { "name": "Reebok Classic Leather","brand": "Reebok","price": 4999  }
]
```

```
GET http://localhost:8080/api/products/filter/category/electronics
```
```json
[
  { "name": "Sony WH-1000XM5 Headphones", "price": 29999 },
  { "name": "Samsung Galaxy Buds Pro",    "price": 11999 },
  { "name": "Apple AirPods Pro",          "price": 24999 }
]
```

```
GET http://localhost:8080/api/products/filter/category/sports
```
```json
[
  { "name": "SG Cricket Bat English Willow", "price": 3499 },
  { "name": "Nivia Football Size 5",         "price": 899  }
]
```

```
GET http://localhost:8080/api/products/filter/category/fitness
```
```json
[
  { "name": "Boldfit Yoga Mat 6mm",        "price": 799 },
  { "name": "Lifelong Resistance Bands Set","price": 599 }
]
```

---

### Filter by Max Price (Elasticsearch only)

```
GET http://localhost:8080/api/products/filter/price?max=5000
```
```json
[
  { "name": "Reebok Classic Leather",       "price": 4999 },
  { "name": "SG Cricket Bat English Willow","price": 3499 },
  { "name": "Nivia Football Size 5",        "price": 899  },
  { "name": "Boldfit Yoga Mat 6mm",         "price": 799  },
  { "name": "Lifelong Resistance Bands Set","price": 599  }
]
```

```
GET http://localhost:8080/api/products/filter/price?max=1000
```
```json
[
  { "name": "Nivia Football Size 5",        "price": 899 },
  { "name": "Boldfit Yoga Mat 6mm",         "price": 799 },
  { "name": "Lifelong Resistance Bands Set","price": 599 }
]
```

---

### Filter by Category + Price (Elasticsearch only)

```
GET http://localhost:8080/api/products/filter?category=footwear&max=9000
```
```json
[
  { "name": "Nike Air Max 270",     "price": 8999 },
  { "name": "Puma RS-X Sneakers",   "price": 6999 },
  { "name": "Reebok Classic Leather","price": 4999 }
]
```

```
GET http://localhost:8080/api/products/filter?category=electronics&max=15000
```
```json
[
  { "name": "Samsung Galaxy Buds Pro", "price": 11999 }
]
```

---

### Get by ID (from MongoDB)

```
GET http://localhost:8080/api/products/6a34cbc4742fe320ed6a99e2
```
```json
{
  "id": "6a34cbc4742fe320ed6a99e2",
  "name": "Samsung Galaxy Buds Pro",
  "brand": "Samsung",
  "category": "electronics",
  "price": 11999,
  "description": "True wireless earbuds with active noise cancellation",
  "stock": 35,
  "createdAt": "2026-06-19",
  "updatedAt": "2026-06-19"
}
```

---

### Create New Product (saves to MongoDB + ES)

```
POST http://localhost:8080/api/products
Content-Type: application/json
```
```json
{
  "name": "New Nike Shoes",
  "brand": "Nike",
  "category": "footwear",
  "price": 7999.0,
  "description": "Brand new Nike running shoes",
  "stock": 10
}
```

Response:
```json
{
  "id": "6a34d146f6b544fad80ac5d0",
  "name": "New Nike Shoes",
  "brand": "Nike",
  "category": "footwear",
  "price": 7999.0,
  "description": "Brand new Nike running shoes",
  "stock": 10,
  "createdAt": "2026-06-19",
  "updatedAt": "2026-06-19"
}
```

---

### Update Product (MongoDB + ES both updated)

```
PUT http://localhost:8080/api/products/{id}
Content-Type: application/json
```
```json
{
  "name": "Updated Nike Shoes",
  "brand": "Nike",
  "category": "footwear",
  "price": 6999.0,
  "description": "Updated description",
  "stock": 5
}
```

---

### Delete Product (removed from both MongoDB + ES)

```
DELETE http://localhost:8080/api/products/6a34cbc4742fe320ed6a99e2
```
```
204 No Content
```

---

### Bulk Sync (fixes ES if out of sync)

```
POST http://localhost:8080/api/products/sync
```
```
Synced 11 products from MongoDB to Elasticsearch
```

---

## Elasticsearch Direct Queries

You can check ES directly in the browser — no Spring Boot needed.

```
# All records
http://localhost:9200/products/_search

# Count
http://localhost:9200/products/_count

# All indices
http://localhost:9200/_cat/indices?v

# Cluster health
http://localhost:9200/_cluster/health
```

**All records response:**
```json
{
  "took": 7,
  "hits": {
    "total": { "value": 10 },
    "hits": [
      {
        "_index": "products",
        "_id": "6a34cbc1742fe320ed6a99de",
        "_source": {
          "name": "Adidas Ultraboost 22",
          "brand": "Adidas",
          "category": "footwear",
          "price": 12999,
          "createdAt": "2026-06-19"
        }
      }
    ]
  }
}
```

**Count response:**
```json
{
  "count": 10,
  "_shards": { "total": 1, "successful": 1 }
}
```

**Indices response:**
```
health status index    pri rep docs.count store.size
green  open   products   1   0         10     37.1kb
```

---

## Data Notes

### Initial Seed Data (11 products loaded on startup)

| Name | Brand | Category | Price |
|---|---|---|---|
| Nike Air Max 270 | Nike | footwear | ₹8,999 |
| Adidas Ultraboost 22 | Adidas | footwear | ₹12,999 |
| Puma RS-X Sneakers | Puma | footwear | ₹6,999 |
| Reebok Classic Leather | Reebok | footwear | ₹4,999 |
| Sony WH-1000XM5 Headphones | Sony | electronics | ₹29,999 |
| Samsung Galaxy Buds Pro | Samsung | electronics | ₹11,999 |
| Apple AirPods Pro | Apple | electronics | ₹24,999 |
| SG Cricket Bat English Willow | SG | sports | ₹3,499 |
| Nivia Football Size 5 | Nivia | sports | ₹899 |
| Boldfit Yoga Mat 6mm | Boldfit | fitness | ₹799 |
| Lifelong Resistance Bands Set | Lifelong | fitness | ₹599 |

### After Testing — 10 Records Remain

During testing, **2 products were deleted**:
- `6a34d146f6b544fad80ac5d0` — "New Nike Shoes" (created during POST test, then deleted)
- `6a34cbc4742fe320ed6a99e2` — "Samsung Galaxy Buds Pro" (existing product, deleted)

After running `POST /api/products/sync`, both MongoDB and Elasticsearch show **10 records**.

---

## Common Errors and Fixes

| Error | Cause | Fix |
|---|---|---|
| `Connection refused` | ES not started | Run `elasticsearch.bat` |
| `401 Unauthorized` | Security enabled | Add `xpack.security.enabled: false` |
| `No such host is known (http)` | `http://` in yaml uris | Change to `localhost:9200` (no http://) |
| `SSL handshake failed` | SSL enabled | Add `xpack.security.http.ssl.enabled: false` |
| `Unable to convert value to LocalDateTime` | Wrong date type | Use `LocalDate` instead of `LocalDateTime` |
| `OutOfMemoryError` | Not enough heap | Create `memory.options` with `-Xms512m -Xmx512m` |
| `Cluster status YELLOW` | Replica unassigned | Set `replicas = 0` in `@Setting` |
| `ES count != MongoDB count` | Out of sync | Call `POST /api/products/sync` |

---

## How to Run

**Prerequisites:**
- Java 17+
- MongoDB running on port `27017`
- Elasticsearch 9.4.2 running on port `9200`

```bash
git clone <your-repo-url>
cd seachfilter
./mvnw spring-boot:run
```

App starts on `http://localhost:8080`
On startup — 11 products are automatically loaded into MongoDB and synced to Elasticsearch.
