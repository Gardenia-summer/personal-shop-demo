package com.personalshop.service.impl;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.personalshop.common.PageResult;
import com.personalshop.dto.ProductCreateRequest;
import com.personalshop.dto.ProductUpdateRequest;
import com.personalshop.entity.Product;
import com.personalshop.entity.ProductCategory;
import com.personalshop.enums.ProductStatus;
import com.personalshop.exception.BusinessException;
import com.personalshop.mapper.ProductCategoryMapper;
import com.personalshop.mapper.ProductMapper;
import com.personalshop.service.ProductService;
import com.personalshop.vo.ProductCategoryVO;
import com.personalshop.vo.ProductVO;

@Service
public class ProductServiceImpl implements ProductService {

    private static final String CATEGORY_ENABLED = "ENABLE";

    private final ProductMapper productMapper;
    private final ProductCategoryMapper categoryMapper;

    public ProductServiceImpl(ProductMapper productMapper, ProductCategoryMapper categoryMapper) {
        this.productMapper = productMapper;
        this.categoryMapper = categoryMapper;
    }

    @Override
    public PageResult<ProductVO> listOnSaleProducts(
            long page,
            long size,
            String keyword,
            Long categoryId
    ) {
        LambdaQueryWrapper<Product> query = baseListQuery(keyword)
                .eq(Product::getStatus, ProductStatus.ON_SALE.name())
                .eq(categoryId != null, Product::getCategoryId, categoryId);
        return selectPage(page, size, query);
    }

    @Override
    public ProductVO getOnSaleProduct(Long id) {
        Product product = productMapper.selectOne(Wrappers.<Product>lambdaQuery()
                .eq(Product::getId, id)
                .eq(Product::getStatus, ProductStatus.ON_SALE.name()));
        if (product == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "商品不存在或尚未上架");
        }
        return toProductVO(product, loadCategoryNames(List.of(product)));
    }

    @Override
    public List<ProductCategoryVO> listEnabledCategories() {
        return categoryMapper.selectList(Wrappers.<ProductCategory>lambdaQuery()
                        .eq(ProductCategory::getStatus, CATEGORY_ENABLED)
                        .orderByAsc(ProductCategory::getSort)
                        .orderByAsc(ProductCategory::getId))
                .stream()
                .map(category -> new ProductCategoryVO(
                        category.getId(),
                        category.getName(),
                        category.getParentId()
                ))
                .toList();
    }

    @Override
    public PageResult<ProductVO> listAdminProducts(
            long page,
            long size,
            String keyword,
            String status
    ) {
        LambdaQueryWrapper<Product> query = baseListQuery(keyword);
        if (StringUtils.hasText(status)) {
            query.eq(Product::getStatus, ProductStatus.parse(status).name());
        }
        return selectPage(page, size, query);
    }

    @Override
    public ProductVO getAdminProduct(Long id) {
        Product product = getExistingProduct(id);
        return toProductVO(product, loadCategoryNames(List.of(product)));
    }

    @Override
    @Transactional
    public ProductVO createProduct(ProductCreateRequest request) {
        validateCategory(request.categoryId());

        Product product = new Product();
        product.setName(request.name().trim());
        product.setSubtitle(normalizeNullable(request.subtitle()));
        product.setDescription(normalizeNullable(request.description()));
        product.setCategoryId(request.categoryId());
        product.setPrice(request.price());
        product.setStock(request.stock());
        product.setCoverImage(normalizeNullable(request.coverImage()));
        product.setStatus(ProductStatus.DRAFT.name());
        product.setSort(request.sort() == null ? 0 : request.sort());
        product.setDeleted(0);
        productMapper.insert(product);

        return getAdminProduct(product.getId());
    }

    @Override
    @Transactional
    public ProductVO updateProduct(Long id, ProductUpdateRequest request) {
        Product product = getExistingProduct(id);
        validateCategory(request.categoryId());

        product.setName(request.name().trim());
        product.setSubtitle(normalizeNullable(request.subtitle()));
        product.setDescription(normalizeNullable(request.description()));
        product.setCategoryId(request.categoryId());
        product.setPrice(request.price());
        product.setCoverImage(normalizeNullable(request.coverImage()));
        product.setSort(request.sort() == null ? 0 : request.sort());
        productMapper.updateById(product);

        return getAdminProduct(id);
    }

    @Override
    @Transactional
    public void deleteProduct(Long id) {
        Product product = getExistingProduct(id);
        productMapper.deleteById(product.getId());
    }

    @Override
    @Transactional
    public ProductVO updateProductStatus(Long id, String status) {
        Product product = getExistingProduct(id);
        product.setStatus(ProductStatus.parse(status).name());
        productMapper.updateById(product);
        return getAdminProduct(id);
    }

    @Override
    @Transactional
    public ProductVO updateProductStock(Long id, Integer stock) {
        if (stock == null || stock < 0) {
            throw new IllegalArgumentException("商品库存不能小于 0");
        }

        Product product = getExistingProduct(id);
        product.setStock(stock);
        productMapper.updateById(product);
        return getAdminProduct(id);
    }

    private PageResult<ProductVO> selectPage(
            long page,
            long size,
            LambdaQueryWrapper<Product> query
    ) {
        query.orderByAsc(Product::getSort).orderByDesc(Product::getId);
        IPage<Product> result = productMapper.selectPage(new Page<>(page, size), query);
        Map<Long, String> categoryNames = loadCategoryNames(result.getRecords());
        List<ProductVO> records = result.getRecords().stream()
                .map(product -> toProductVO(product, categoryNames))
                .toList();

        return new PageResult<>(
                records,
                result.getTotal(),
                result.getCurrent(),
                result.getSize(),
                result.getPages()
        );
    }

    private LambdaQueryWrapper<Product> baseListQuery(String keyword) {
        LambdaQueryWrapper<Product> query = Wrappers.lambdaQuery();
        if (StringUtils.hasText(keyword)) {
            String normalizedKeyword = keyword.trim();
            query.and(wrapper -> wrapper
                    .like(Product::getName, normalizedKeyword)
                    .or()
                    .like(Product::getSubtitle, normalizedKeyword));
        }
        return query;
    }

    private Product getExistingProduct(Long id) {
        Product product = productMapper.selectById(id);
        if (product == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "商品不存在");
        }
        return product;
    }

    private void validateCategory(Long categoryId) {
        ProductCategory category = categoryMapper.selectById(categoryId);
        if (category == null || !CATEGORY_ENABLED.equals(category.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "商品分类不存在或已停用");
        }
    }

    private Map<Long, String> loadCategoryNames(List<Product> products) {
        Set<Long> categoryIds = products.stream()
                .map(Product::getCategoryId)
                .collect(Collectors.toSet());
        if (categoryIds.isEmpty()) {
            return Collections.emptyMap();
        }

        return categoryMapper.selectByIds(categoryIds).stream()
                .collect(Collectors.toMap(
                        ProductCategory::getId,
                        ProductCategory::getName,
                        (first, ignored) -> first
                ));
    }

    private ProductVO toProductVO(Product product, Map<Long, String> categoryNames) {
        return new ProductVO(
                product.getId(),
                product.getName(),
                product.getSubtitle(),
                product.getDescription(),
                product.getCategoryId(),
                categoryNames.get(product.getCategoryId()),
                product.getPrice(),
                product.getStock(),
                product.getCoverImage(),
                product.getStatus(),
                product.getSort(),
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }

    private String normalizeNullable(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
