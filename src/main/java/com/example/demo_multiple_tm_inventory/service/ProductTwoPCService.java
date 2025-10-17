package com.example.demo_multiple_tm_inventory.service;

import com.example.demo_multiple_tm_inventory.model.Product;
import com.example.demo_multiple_tm_inventory.dto.ProductDto;
import com.example.demo_multiple_tm_inventory.dto.ResponseStatusDto;
import com.example.demo_multiple_tm_inventory.exception.CustomException;
import com.example.demo_multiple_tm_inventory.mapper.ProductMapper;
import com.example.demo_multiple_tm_inventory.repository.ProductTwoPCRepository;
import com.scalar.db.api.TwoPhaseCommitTransaction;
import com.scalar.db.api.TwoPhaseCommitTransactionManager;
import com.scalar.db.io.Key;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;

/**
 * Two-Phase Commit (2PC) Service for Product
 *
 * This service extends Base2PCService and provides CRUD operations.
 * It joins an existing transaction using the provided transaction ID.
 *
 * Key characteristics:
 * - All CRUD methods accept DTO and transaction ID parameters
 * - Converts DTO to Model before calling Repository
 * - Uses manager.join(transactionId) for CRUD operations
 * - Does NOT commit in CRUD methods (BFF orchestrates commit via REST)
 * - Inherits lifecycle methods (prepare, validate, commit, rollback) from Base2PCService
 */
@Slf4j
@Service
public class ProductTwoPCService extends BaseTwoPCService {

    @Autowired
    ProductTwoPCRepository productRepository;

    public ProductTwoPCService(TwoPhaseCommitTransactionManager manager) {
        super(manager);
    }

    // Create Record
    public ResponseStatusDto insertProduct(ProductDto productDto, String transactionId) throws CustomException {
        TwoPhaseCommitTransaction transaction = null;
        try {
            Product product = ProductMapper.mapToProduct(productDto);
            transaction = manager.join(transactionId);
            product = productRepository.insertProduct(transaction, product);
            return ResponseStatusDto.builder().code(0).message("").build();
        } catch (Exception e) {
            handleTransactionException(e, transaction);
            throw new CustomException(e, determineErrorCode(e));
        }
    }

    // Upsert Record
    public ResponseStatusDto upsertProduct(ProductDto productDto, String transactionId) throws CustomException {
        TwoPhaseCommitTransaction transaction = null;
        try {
            Product product = ProductMapper.mapToProduct(productDto);
            transaction = manager.join(transactionId);
            product = productRepository.upsertProduct(transaction, product);
            return ResponseStatusDto.builder().code(0).message("").build();
        } catch (Exception e) {
            handleTransactionException(e, transaction);
            throw new CustomException(e, determineErrorCode(e));
        }
    }

    // Retrieve Record
    public ProductDto getProduct(ProductDto productDto, String transactionId) throws CustomException {
        TwoPhaseCommitTransaction transaction = null;
        try {
            Product product = ProductMapper.mapToProduct(productDto);
            transaction = manager.join(transactionId);
            product = productRepository.getProduct(transaction, product);
            return ProductMapper.mapToProductDto(product);
        } catch (Exception e) {
            handleTransactionException(e, transaction);
            throw new CustomException(e, determineErrorCode(e));
        }
    }

    // Update Record
    public ResponseStatusDto updateProduct(ProductDto productDto, String transactionId) throws CustomException {
        TwoPhaseCommitTransaction transaction = null;
        try {
            Product product = ProductMapper.mapToProduct(productDto);
            transaction = manager.join(transactionId);
            product = productRepository.updateProduct(transaction, product);
            return ResponseStatusDto.builder().code(0).message("").build();
        } catch (Exception e) {
            handleTransactionException(e, transaction);
            throw new CustomException(e, determineErrorCode(e));
        }
    }

    // Delete Record
    public ResponseStatusDto deleteProduct(ProductDto productDto, String transactionId) throws CustomException {
        TwoPhaseCommitTransaction transaction = null;
        try {
            Product product = ProductMapper.mapToProduct(productDto);
            transaction = manager.join(transactionId);
            productRepository.deleteProduct(transaction, product);
            return ResponseStatusDto.builder().code(0).message("").build();
        } catch (Exception e) {
            handleTransactionException(e, transaction);
            throw new CustomException(e, determineErrorCode(e));
        }
    }

    // Retrieve All Records
    public List<ProductDto> getProductListAll(String transactionId) throws CustomException {
        TwoPhaseCommitTransaction transaction = null;
        List<Product> productList = new ArrayList<>();
        try {
            transaction = manager.join(transactionId);
            productList = productRepository.getProductListAll(transaction);
            return ProductMapper.mapToProductDtoList(productList);
        } catch (Exception e) {
            handleTransactionException(e, transaction);
            throw new CustomException(e, determineErrorCode(e));
        }
    }

    // Retrieve Records by Partition Key
    public List<ProductDto> getProductListByPk(ProductDto productDto, String transactionId) throws CustomException {
        TwoPhaseCommitTransaction transaction = null;
        List<Product> productList = new ArrayList<>();
        try {
            Product product = ProductMapper.mapToProduct(productDto);
            Key partitionKey = product.getPartitionKey();
            transaction = manager.join(transactionId);
            productList = productRepository.getProductListByPk(transaction, partitionKey);
            return ProductMapper.mapToProductDtoList(productList);
        } catch (Exception e) {
            handleTransactionException(e, transaction);
            throw new CustomException(e, determineErrorCode(e));
        }
    }
}
