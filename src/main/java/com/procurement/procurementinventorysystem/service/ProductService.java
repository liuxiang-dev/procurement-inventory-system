package com.procurement.procurementinventorysystem.service;

import com.procurement.procurementinventorysystem.entity.Product;
import com.procurement.procurementinventorysystem.mapper.ProductMapper;
import org.springframework.stereotype.Service;
import com.procurement.procurementinventorysystem.entity.ProductCategory;
import com.procurement.procurementinventorysystem.exception.DuplicateProductCodeException;
import java.math.BigDecimal;
import java.util.List;
import com.procurement.procurementinventorysystem.exception.InvalidParameterException;
import com.procurement.procurementinventorysystem.exception.ProductNotFoundException;
import com.procurement.procurementinventorysystem.dto.PageResult;
import java.util.Objects;

@Service
public class ProductService {
    private final ProductMapper productMapper;
    private final ProductCategoryService categoryService;
    public ProductService(ProductMapper productMapper,ProductCategoryService categoryService){
        this.productMapper = productMapper;
        this.categoryService = categoryService;
    }

    public List<Product> findAll(){
        return productMapper.findAll();
    }
    public int create(Product product){
        if(product == null
                || product.getProductCode() == null
                || product.getProductCode().isBlank()
                || product.getName() == null
                || product.getName().isBlank()
                || product.getCategoryId() == null
                || product.getUnit() == null
                || product.getUnit().isBlank()
                || product.getReferencePrice() == null){
            throw new IllegalArgumentException("商品必填信息不能为空");
        }
        // 2. 检查价格
        if (product.getReferencePrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("商品价格不能为负数");
        }
        //检查商品编码是否重复
        if(productMapper.countByProductCode(product.getProductCode()) > 0){
            throw new DuplicateProductCodeException("商品编码已存在");

        }

        //检查分类是否存在
        ProductCategory category =
                categoryService.findById(product.getCategoryId());

        //检查分类是否启用
        if (!Integer.valueOf(1).equals(category.getStatus())) {
            throw new IllegalArgumentException("商品分类已停用");
        }

        //6.新增商品
        return productMapper.insert(product);
    }

    public Product findById(Long id){
        Product product = productMapper.findById(id);
        if(product == null){
            throw new ProductNotFoundException("商品不存在");
        }
        return product;
    }

    public int deactivate(Long id){
        //检查是否存在
        Product product = findById(id);

        //如果商品停用则返回0
        if(Integer.valueOf(0).equals(product.getStatus())){
            return 0;
        }
        // 执行商品停用
        return productMapper.deactivate(id);
  }
    public int update(Product product){
        if (product == null
                || product.getId() == null
                || product.getProductCode() == null
                || product.getProductCode().isBlank()
                || product.getName() == null
                || product.getName().isBlank()
                || product.getCategoryId() == null
                || product.getUnit() == null
                || product.getUnit().isBlank()
                || product.getReferencePrice() == null){
            throw new IllegalArgumentException("商品必填信息不能为空");
        }
        //检查商品是否存在,同时用新变量承接为数据库已有商品
        Product oldProduct = findById(product.getId());
        if(! Objects.equals(oldProduct.getUnit(), product.getUnit()) ){
            throw new IllegalArgumentException("商品单位不允许修改");
        }
        //检查其他商品是否占用该编码
        if(productMapper.countByProductCodeExcludingId(product) > 0){
            throw new DuplicateProductCodeException("商品编码已存在");
        }

        //检查价格
        if (product.getReferencePrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("商品价格不能为负数");
        }



        // 检查分类是否存在
        ProductCategory category = categoryService.findById(product.getCategoryId());

        // 检查分类是否启用
        if (!Integer.valueOf(1).equals(category.getStatus())) {
            throw new IllegalArgumentException("商品分类已停用");
        }
        // 执行修改
        return productMapper.update(product);



    }

    public List<Product> findByConditions(
            String name, Long categoryId, Integer status
    ){
        if(categoryId != null && categoryId <= 0){
            throw new InvalidParameterException("分类ID必须大于0");
        }
        if (status != null && status != 0 && status != 1) {
            throw new InvalidParameterException("商品状态只能为0或1");
        }

        if (name != null) {
            name = name.strip();
        }

        return productMapper.findByConditions(
                name, categoryId, status);

    }


    public PageResult<Product> findByPage(
            String name, Long categoryId, Integer status, int page, int size
    ){
        if (page < 1){
            throw new InvalidParameterException("页码必须去大于0");
        }

        if (size < 1 || size > 100){
            throw new InvalidParameterException("每页数量必须在1到100之间");
        }

        if (categoryId != null && categoryId <= 0){
            throw new InvalidParameterException("分类ID必须大于0");
        }

        if (status != null && status != 1 && status != 0){
            throw new InvalidParameterException("商品状态只能为0或1");
        }
         if(name != null){
             name = name.strip();
         }
         long offset = (long)(page - 1) * size;
        long total = productMapper.countByConditions(
                name, categoryId,status);
        List<Product> records = productMapper.findByPage(
                name, categoryId,status,size,offset);

        long totalPages = total / size;

        if(total %size != 0){
            totalPages++;
        }
        return new PageResult<>(
                records,total,page, size,totalPages
        );
    }

}
