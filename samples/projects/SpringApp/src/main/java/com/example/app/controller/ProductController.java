package com.example.app.controller;

import com.example.app.dto.ProductDTO;
import com.example.app.service.ProductService;
import java.util.List;

public class ProductController {
    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    public ProductDTO create(ProductDTO dto) {
        return service.createProduct(dto);
    }

    public ProductDTO getById(Long id) {
        return service.getProductById(id).orElse(null);
    }

    public List<ProductDTO> getAll() {
        return service.getAllProducts();
    }

    public void delete(Long id) {
        service.deleteProduct(id);
    }
}
