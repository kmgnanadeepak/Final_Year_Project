package com.example.app.service;

import com.example.app.dto.ProductDTO;
import com.example.app.entity.Product;
import com.example.app.repository.ProductRepository;
import java.util.List;
import java.util.Optional;

public class ProductService {
    private final ProductRepository repository;

    public ProductService(ProductRepository repository) {
        this.repository = repository;
    }

    public ProductDTO createProduct(ProductDTO dto) {
        if (dto.getPrice() == null || dto.getPrice() < 0) {
            throw new IllegalArgumentException("Price must be positive");
        }
        if (dto.getStock() == null || dto.getStock() < 0) {
            throw new IllegalArgumentException("Stock must be non-negative");
        }
        Product product = new Product(dto.getName(), dto.getPrice(), dto.getStock());
        Product saved = repository.save(product);
        return new ProductDTO(saved.getName(), saved.getPrice(), saved.getStock());
    }

    public Optional<ProductDTO> getProductById(Long id) {
        return repository.findById(id).map(p -> new ProductDTO(p.getName(), p.getPrice(), p.getStock()));
    }

    public List<ProductDTO> getAllProducts() {
        return repository.findAll().stream()
                .map(p -> new ProductDTO(p.getName(), p.getPrice(), p.getStock()))
                .toList();
    }

    public void deleteProduct(Long id) {
        repository.deleteById(id);
    }
}
