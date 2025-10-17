package com.example.demo_multiple_tm_inventory.controller;

import com.example.demo_multiple_tm_inventory.service.ProductTwoPCBffService;
import com.example.demo_multiple_tm_inventory.dto.ProductDto;
import com.example.demo_multiple_tm_inventory.dto.ApiResponse;
import com.example.demo_multiple_tm_inventory.dto.ResponseStatusDto;
import com.example.demo_multiple_tm_inventory.exception.CustomException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

/**
 * Two-Phase Commit BFF Controller for Product
 *
 * This BFF controller coordinates distributed transactions across multiple 2PC microservices.
 * It starts a transaction, calls 2PC endpoints with transaction ID propagation, and orchestrates
 * the 2PC protocol (prepare, validate, commit/rollback).
 *
 * Key differences from standard controller:
 * - Orchestrates calls to multiple 2PC services
 * - Manages 2PC lifecycle (start, propagate, prepare, validate, commit/rollback)
 * - No SQL execution endpoints
 */
@RequestMapping(value = "/product-two-pc-bff")
@RestController
public class ProductTwoPCBffController {
    @Autowired
    private ProductTwoPCBffService productTwoPCBffService;

    @PostMapping
    public ResponseEntity<ApiResponse<Void>> insertProduct(@RequestBody ProductDto productDto) {
        ResponseStatusDto status = productTwoPCBffService.insertProduct(productDto);
        return ResponseEntity.ok(ApiResponse.fromResponseStatus(status));
    }

    @PostMapping("/upsert")
    public ResponseEntity<ApiResponse<Void>> upsertProduct(@RequestBody ProductDto productDto) {
        ResponseStatusDto status = productTwoPCBffService.upsertProduct(productDto);
        return ResponseEntity.ok(ApiResponse.fromResponseStatus(status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ProductDto>> getProduct(@PathVariable("id") Integer id) {
        ProductDto productDto = ProductDto.builder()
            .id(id)
            .build();
        ProductDto result = productTwoPCBffService.getProduct(productDto);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @PutMapping
    public ResponseEntity<ApiResponse<Void>> updateProduct(@RequestBody ProductDto productDto) {
        ResponseStatusDto status = productTwoPCBffService.updateProduct(productDto);
        return ResponseEntity.ok(ApiResponse.fromResponseStatus(status));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteProduct(@PathVariable("id") Integer id) {
        ProductDto productDto = ProductDto.builder()
            .id(id)
            .build();
        ResponseStatusDto status = productTwoPCBffService.deleteProduct(productDto);
        return ResponseEntity.ok(ApiResponse.fromResponseStatus(status));
    }

    @GetMapping("/scan-by-pk/{id}")
    public ResponseEntity<ApiResponse<List<ProductDto>>> getProductByPk(@PathVariable("id") Integer id) {
        ProductDto productDto = ProductDto.builder()
            .id(id)
            .build();
        List<ProductDto> result = productTwoPCBffService.getProductListByPk(productDto);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/scan-all")
    public ResponseEntity<ApiResponse<List<ProductDto>>> getProductListAll() {
        List<ProductDto> result = productTwoPCBffService.getProductListAll();
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @ExceptionHandler(value = CustomException.class)
    public ResponseEntity<ApiResponse<Void>> handleScalarDbException(CustomException ex) {
        ApiResponse<Void> errorResponse = ApiResponse.error(ex.getErrorCode(), ex.getMessage());
        return switch (ex.getErrorCode()) {
            case 9100, 9400 -> new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
            case 9200, 9300 -> new ResponseEntity<>(errorResponse, HttpStatus.INTERNAL_SERVER_ERROR);
            default -> new ResponseEntity<>(errorResponse, HttpStatus.INTERNAL_SERVER_ERROR);
        };
    }
}
