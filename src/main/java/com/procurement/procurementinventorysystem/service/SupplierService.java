package com.procurement.procurementinventorysystem.service;

import com.procurement.procurementinventorysystem.exception.DuplicateProductCodeException;
import com.procurement.procurementinventorysystem.exception.DuplicateSupplierCodeException;
import com.procurement.procurementinventorysystem.exception.SupplierNotFoundException;
import com.procurement.procurementinventorysystem.entity.Supplier;
import com.procurement.procurementinventorysystem.exception.ProductNotFoundException;
import com.procurement.procurementinventorysystem.mapper.SupplierMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import com.procurement.procurementinventorysystem.exception.InvalidParameterException;
import org.springframework.dao.DuplicateKeyException;
@Service
public class SupplierService {
    private final SupplierMapper supplierMapper;
    public SupplierService  (SupplierMapper supplierMapper){
        this.supplierMapper = supplierMapper;
    }

    public List<Supplier> findAll(){
        return supplierMapper.findAll();
    }

    public Supplier findById(Long id){
        Supplier supplier = supplierMapper.findById(id);
        if(supplier == null){
            throw new SupplierNotFoundException("供应商不存在");
        }
        return supplier;
    }

    public int create(Supplier supplier){
        //检查必填信息
        if(supplier == null
        || supplier.getSupplierCode() ==null
        || supplier.getSupplierCode().isBlank()
        || supplier.getName() == null
        || supplier.getName().isBlank())
        {
            throw new InvalidParameterException("供应商必填信息不能为空");
        }
        //检查是否编码重复
        if(supplierMapper.countByCode( supplier.getSupplierCode()) > 0){
            throw new DuplicateSupplierCodeException("供应商编码已存在");
        }
        try {
            return supplierMapper.insert(supplier);
        } catch (DuplicateKeyException e) {
            throw new DuplicateSupplierCodeException("供应商编码已存在");
        }

    }

    public int update(Long id, Supplier supplier){
        findById(id);

        if(supplier == null
        || supplier.getName() == null
        || supplier.getName().isBlank()
        ){
            throw new InvalidParameterException("供应商必填信息不能为空");
        }
        supplier.setId(id);
        return supplierMapper.update(supplier);

    }

    public int  deactivate(Long id){
        findById(id);
         return supplierMapper.deactivate(id);
    }

}
