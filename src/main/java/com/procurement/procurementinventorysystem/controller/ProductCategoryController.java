package com.procurement.procurementinventorysystem.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import com.procurement.procurementinventorysystem.entity.ProductCategory;
import com.procurement.procurementinventorysystem.service.ProductCategoryService;
import org.springframework.web.bind.annotation.*;
import com.procurement.procurementinventorysystem.exception.DuplicateCategoryException;
import java.util.List;
import com.procurement.procurementinventorysystem.exception.CategoryNotFoundException;
import org.springframework.web.bind.annotation.PutMapping;
import com.procurement.procurementinventorysystem.exception.ProductNotFoundException;

@RestController
@RequestMapping("/api/categories")
public class ProductCategoryController {
    private final ProductCategoryService categoryService;
    public ProductCategoryController(ProductCategoryService categoryService){
        this.categoryService = categoryService;
    }

    @GetMapping
    public List<ProductCategory> findAll(){
        return categoryService.findAll();
    }
    @PostMapping
    public int create(@RequestBody ProductCategory category){
        return categoryService.create(category);
    }

    @GetMapping("/{id}")
    public ProductCategory findById(@PathVariable Long id){
        return categoryService.findById(id);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> handleIllegalArgument(IllegalArgumentException e){
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    }
    @ExceptionHandler(DuplicateCategoryException.class)
    public ResponseEntity<String> handleDuplicateCategory(
            DuplicateCategoryException e) {

        return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
    }
    @ExceptionHandler(CategoryNotFoundException.class)
    public ResponseEntity<String> handleCategoryNotFound(
            CategoryNotFoundException e) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(e.getMessage());
    }
    @PutMapping("/{id}")
    public int update(@PathVariable Long id,
                      @RequestBody ProductCategory category){
        category.setId(id);
        return categoryService.update(category);
    }

    @PatchMapping("/{id}/deactivate")
    public int deactivate(@PathVariable Long id){
        return categoryService.deactivate(id);
    }








}
