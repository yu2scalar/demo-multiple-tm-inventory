package com.example.demo_multiple_tm_inventory.controller;

import com.example.demo_multiple_tm_inventory.service.ProductTwoPCService;
import com.example.demo_multiple_tm_inventory.service.BaseTwoPCService;
import com.example.demo_multiple_tm_inventory.dto.ProductDto;
import com.example.demo_multiple_tm_inventory.dto.ApiResponse;
import com.example.demo_multiple_tm_inventory.dto.ResponseStatusDto;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

/**
 * Two-Phase Commit (2PC) Controller for Product
 *
 * This controller extends BaseTwoPCController and provides CRUD endpoints.
 * It receives a transaction ID via the ScalarDB-Transaction-ID header.
 *
 * Key characteristics:
 * - All CRUD methods accept ScalarDB-Transaction-ID header
 * - Transaction is joined in the service layer using manager.join()
 * - Transaction commit is handled by BFF via /commit endpoint
 * - Inherits lifecycle endpoints (prepare, validate, commit, rollback) from BaseTwoPCController
 */
@RequestMapping(value = "/product-two-pc")
@RestController
public class ProductTwoPCController extends BaseTwoPCController {
    @Autowired
    private ProductTwoPCService productService;

    @Override
    protected BaseTwoPCService getService() {
        return productService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Void>> insertProduct(
            @RequestBody ProductDto productDto,
            @RequestHeader("ScalarDB-Transaction-ID") String transactionId) {
        ResponseStatusDto status = productService.insertProduct(productDto, transactionId);
        return ResponseEntity.ok(ApiResponse.fromResponseStatus(status));
    }

    @PostMapping("/upsert")
    public ResponseEntity<ApiResponse<Void>> upsertProduct(
            @RequestBody ProductDto productDto,
            @RequestHeader("ScalarDB-Transaction-ID") String transactionId) {
        ResponseStatusDto status = productService.upsertProduct(productDto, transactionId);
        return ResponseEntity.ok(ApiResponse.fromResponseStatus(status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ProductDto>> getProduct(
            @PathVariable("id") Integer id,
            @RequestHeader("ScalarDB-Transaction-ID") String transactionId) {
        ProductDto productDto = ProductDto.builder()
            .id(id)
            .build();
        ProductDto result = productService.getProduct(productDto, transactionId);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @PutMapping
    public ResponseEntity<ApiResponse<Void>> updateProduct(
            @RequestBody ProductDto productDto,
            @RequestHeader("ScalarDB-Transaction-ID") String transactionId) {
        ResponseStatusDto status = productService.updateProduct(productDto, transactionId);
        return ResponseEntity.ok(ApiResponse.fromResponseStatus(status));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteProduct(
            @PathVariable("id") Integer id,
            @RequestHeader("ScalarDB-Transaction-ID") String transactionId) {
        ProductDto productDto = ProductDto.builder()
            .id(id)
            .build();
        ResponseStatusDto status = productService.deleteProduct(productDto, transactionId);
        return ResponseEntity.ok(ApiResponse.fromResponseStatus(status));
    }

    @GetMapping("/scan-by-pk/{id}")
    public ResponseEntity<ApiResponse<List<ProductDto>>> getProductByPk(
            @PathVariable("id") Integer id,
            @RequestHeader("ScalarDB-Transaction-ID") String transactionId) {
        ProductDto productDto = ProductDto.builder()
            .id(id)
            .build();
        List<ProductDto> result = productService.getProductListByPk(productDto, transactionId);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/scan-all")
    public ResponseEntity<ApiResponse<List<ProductDto>>> getProductListAll(
            @RequestHeader("ScalarDB-Transaction-ID") String transactionId) {
        List<ProductDto> result = productService.getProductListAll(transactionId);
        return ResponseEntity.ok(ApiResponse.success(result));
    }
}
