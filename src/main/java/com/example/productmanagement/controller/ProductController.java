package com.example.productmanagement.controller;

import com.example.productmanagement.dto.ProductDTO;
import com.example.productmanagement.dto.StockUpdateDTO;
import com.example.productmanagement.model.Category;
import com.example.productmanagement.model.Product;
import com.example.productmanagement.service.CategoryService;
import com.example.productmanagement.service.ProductService;
import io.micrometer.core.annotation.Timed;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import javax.validation.Valid;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Slf4j
public class ProductController {

    private final ProductService productService;
    private final CategoryService categoryService;

    @PostMapping
    @Timed(value = "product.create", description = "Time taken to create a product")
    public ResponseEntity<ProductDTO> createProduct(@Valid @RequestBody ProductDTO productDTO) {
        Product product = convertToEntity(productDTO);
        Product savedProduct = productService.save(product);
        return new ResponseEntity<>(convertToDto(savedProduct), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @Timed(value = "product.get", description = "Time taken to get a product")
    public ResponseEntity<ProductDTO> getProduct(@PathVariable Long id) {
        return productService.findById(id)
                .map(this::convertToDto)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }

    @GetMapping
    @Timed(value = "products.get.all", description = "Time taken to get all products")
    public ResponseEntity<Page<ProductDTO>> getAllProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sort) {

        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(sort));
        Page<Product> products = productService.findAll(pageRequest);
        Page<ProductDTO> productDTOs = products.map(this::convertToDto);
        return ResponseEntity.ok(productDTOs);
    }

    @GetMapping("/search/name")
    public ResponseEntity<Page<ProductDTO>> searchProductsByName(
            @RequestParam String name,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        PageRequest pageRequest = PageRequest.of(page, size);
        Page<Product> products = productService.findByNameContaining(name, pageRequest);
        Page<ProductDTO> productDTOs = products.map(this::convertToDto);
        return ResponseEntity.ok(productDTOs);
    }

    @GetMapping("/search/price")
    public ResponseEntity<Page<ProductDTO>> searchProductsByPriceRange(
            @RequestParam BigDecimal min,
            @RequestParam BigDecimal max,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        PageRequest pageRequest = PageRequest.of(page, size);
        Page<Product> products = productService.findByPriceRange(min, max, pageRequest);
        Page<ProductDTO> productDTOs = products.map(this::convertToDto);
        return ResponseEntity.ok(productDTOs);
    }

    @GetMapping("/search/category")
    public ResponseEntity<Page<ProductDTO>> searchProductsByCategory(
            @RequestParam String category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        PageRequest pageRequest = PageRequest.of(page, size);
        Page<Product> products = productService.findByCategoryName(category, pageRequest);
        Page<ProductDTO> productDTOs = products.map(this::convertToDto);
        return ResponseEntity.ok(productDTOs);
    }

    @PutMapping("/{id}")
    @Timed(value = "product.update", description = "Time taken to update a product")
    public ResponseEntity<ProductDTO> updateProduct(@PathVariable Long id, @Valid @RequestBody ProductDTO productDTO) {
        try {
            Product product = convertToEntity(productDTO);
            Product updatedProduct = productService.update(id, product);
            return ResponseEntity.ok(convertToDto(updatedProduct));
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found", e);
        }
    }

    @PatchMapping("/stock")
    @Timed(value = "product.stock.update", description = "Time taken to update product stock")
    public ResponseEntity<String> updateStock(@Valid @RequestBody StockUpdateDTO stockUpdateDTO) {
        boolean updated = productService.updateStock(stockUpdateDTO.getProductId(), stockUpdateDTO.getQuantity());
        if (updated) {
            return ResponseEntity.ok("Stock updated successfully");
        } else {
            return ResponseEntity.badRequest().body("Failed to update stock. Insufficient quantity.");
        }
    }

    @DeleteMapping("/{id}")
    @Timed(value = "product.delete", description = "Time taken to delete a product")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {
        productService.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    private Product convertToEntity(ProductDTO productDTO) {
        Product product = new Product();
        product.setId(productDTO.getId());
        product.setName(productDTO.getName());
        product.setDescription(productDTO.getDescription());
        product.setPrice(productDTO.getPrice());
        product.setStockQuantity(productDTO.getStockQuantity());

        Set<Category> categories = new HashSet<>();
        if (productDTO.getCategoryNames() != null) {
            for (String categoryName : productDTO.getCategoryNames()) {
                categoryService.findByName(categoryName)
                        .ifPresentOrElse(
                                categories::add,
                                () -> {
                                    Category newCategory = new Category();
                                    newCategory.setName(categoryName);
                                    categories.add(categoryService.save(newCategory));
                                }
                        );
            }
        }
        product.setCategories(categories);

        return product;
    }

    private ProductDTO convertToDto(Product product) {
        ProductDTO productDTO = new ProductDTO();
        productDTO.setId(product.getId());
        productDTO.setName(product.getName());
        productDTO.setDescription(product.getDescription());
        productDTO.setPrice(product.getPrice());
        productDTO.setStockQuantity(product.getStockQuantity());

        Set<String> categoryNames = product.getCategories().stream()
                .map(Category::getName)
                .collect(Collectors.toSet());
        productDTO.setCategoryNames(categoryNames);

        return productDTO;
    }
}