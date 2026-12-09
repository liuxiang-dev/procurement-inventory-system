package com.procurement.procurementinventorysystem.converter;

import com.procurement.procurementinventorysystem.dto.SupplierCreateRequest;
import com.procurement.procurementinventorysystem.dto.SupplierUpdateRequest;
import com.procurement.procurementinventorysystem.entity.Supplier;

public class SupplierConverter {

    public static Supplier toEntity(SupplierCreateRequest request) {
        Supplier supplier = new Supplier();

        supplier.setSupplierCode(request.getSupplierCode());
        supplier.setName(request.getName());
        supplier.setContactPerson(request.getContactPerson());
        supplier.setPhone(request.getPhone());
        supplier.setAddress(request.getAddress());

        return supplier;
    }

    public static Supplier toEntity(SupplierUpdateRequest request) {
        Supplier supplier = new Supplier();

        supplier.setName(request.getName());
        supplier.setContactPerson(request.getContactPerson());
        supplier.setPhone(request.getPhone());
        supplier.setAddress(request.getAddress());

        return supplier;
    }
}