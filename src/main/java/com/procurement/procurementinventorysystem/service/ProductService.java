package com.procurement.procurementinventorysystem.service;

import com.procurement.procurementinventorysystem.entity.Product;
import com.procurement.procurementinventorysystem.mapper.ProductMapper;
import org.springframework.stereotype.Service;
import com.procurement.procurementinventorysystem.entity.ProductCategory;
import com.procurement.procurementinventorysystem.exception.DuplicateProductCodeException;
import java.math.BigDecimal;
import java.util.List;
import com.procurement.procurementinventorysystem.exception.ProductNotFoundException;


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
        //检查商品是否存在
        findById(product.getId());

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

}
