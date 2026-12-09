package com.procurement.procurementinventorysystem.controller;

import com.procurement.procurementinventorysystem.dto.SupplierCreateRequest;
import com.procurement.procurementinventorysystem.entity.Product;
import com.procurement.procurementinventorysystem.entity.Supplier;
import com.procurement.procurementinventorysystem.service.SupplierService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import com.procurement.procurementinventorysystem.dto.SupplierUpdateRequest;
import java.util.List;
import com.procurement.procurementinventorysystem.converter.SupplierConverter;
import com.procurement.procurementinventorysystem.dto.PageResult;

@RestController
@RequestMapping("/api/suppliers")
public class SupplierController {
    private final SupplierService supplierService;
    public SupplierController(SupplierService supplierService){
        this.supplierService = supplierService;
    }

    @GetMapping
    public List<Supplier> findAll(){
        return supplierService.findAll();
    }

    @GetMapping("/{id}")
    public Supplier findById(@PathVariable Long id){
        return supplierService.findById( id);
    }
    @PostMapping
    public int create(@Valid @RequestBody SupplierCreateRequest request){
        Supplier supplier = SupplierConverter.toEntity(request);


        return supplierService.create(supplier);

    }

    @PutMapping("/{id}")
    public int update(@PathVariable Long id,
                      @Valid @RequestBody SupplierUpdateRequest request){
        Supplier supplier = SupplierConverter.toEntity(request);
        return supplierService.update(id, supplier);
    }

    @PatchMapping("/{id}/deactivate")
    public int deactivate(@PathVariable Long id){
        return supplierService.deactivate(id);
    }



}

