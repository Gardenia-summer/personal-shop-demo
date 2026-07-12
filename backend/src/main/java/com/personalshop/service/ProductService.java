package com.personalshop.service;

import java.util.List;

import com.personalshop.common.PageResult;
import com.personalshop.dto.ProductCreateRequest;
import com.personalshop.dto.ProductUpdateRequest;
import com.personalshop.vo.ProductCategoryVO;
import com.personalshop.vo.ProductVO;

public interface ProductService {

    PageResult<ProductVO> listOnSaleProducts(
            long page,
            long size,
            String keyword,
            Long categoryId
    );

    ProductVO getOnSaleProduct(Long id);

    List<ProductCategoryVO> listEnabledCategories();

    PageResult<ProductVO> listAdminProducts(
            long page,
            long size,
            String keyword,
            String status
    );

    ProductVO getAdminProduct(Long id);

    ProductVO createProduct(ProductCreateRequest request);

    ProductVO updateProduct(Long id, ProductUpdateRequest request);

    void deleteProduct(Long id);

    ProductVO updateProductStatus(Long id, String status);

    ProductVO updateProductStock(Long id, Integer stock);
}
