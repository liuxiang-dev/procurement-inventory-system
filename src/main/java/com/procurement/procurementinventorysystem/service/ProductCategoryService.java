package com.procurement.procurementinventorysystem.service;

import com.procurement.procurementinventorysystem.exception.DuplicateCategoryException;
import com.procurement.procurementinventorysystem.entity.ProductCategory;
import com.procurement.procurementinventorysystem.mapper.ProductCategoryMapper;
import org.springframework.stereotype.Service;
import com.procurement.procurementinventorysystem.exception.DuplicateCategoryException;
import java.util.List;
import com.procurement.procurementinventorysystem.exception.CategoryNotFoundException;

@Service
public class  ProductCategoryService {
    private final ProductCategoryMapper categoryMapper;
    public ProductCategoryService(ProductCategoryMapper categoryMapper){
        this.categoryMapper = categoryMapper;
    }
    public List<ProductCategory> findAll(){
        return categoryMapper.findAll();
    }

    public int  create(ProductCategory category){
        if(category == null ||category.getName() == null || category.getName().isBlank()){
            throw new IllegalArgumentException("分类名称不能为空");
        }
        else if(categoryMapper.countByName(category.getName()) > 0){
            throw new DuplicateCategoryException("分类名称已存在");
        }
        return categoryMapper.insert(category);
    }

    public ProductCategory findById(long id){
        ProductCategory category = categoryMapper.findById(id);
        if (category == null){
            throw new CategoryNotFoundException("商品分类不存在");

        }
        return category;
    }

    public int update(ProductCategory category){
        if(category == null ||category.getId() == null || category.getName() == null || category.getName().isBlank()){
            throw new IllegalArgumentException("分类ID或名称不能为空");
        }
        findById(category.getId());
        if (categoryMapper.countByNameExcludingId(category)>0){
            throw new DuplicateCategoryException("分类名称已存在");
        }
        return categoryMapper.update(category);
    }

    public int deactivate(Long id){
        ProductCategory category = findById(id);
        if (category.getStatus() == 0){
            return 0;
        }
        return categoryMapper.deactivate(id);
    }

}
