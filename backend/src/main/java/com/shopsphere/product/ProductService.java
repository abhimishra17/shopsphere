package com.shopsphere.product;

import com.shopsphere.product.dto.ProductDetailResponse;
import com.shopsphere.product.dto.ProductSummaryResponse;
import com.shopsphere.product.dto.ProductVariantResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;

    /**
     * Search & Filter products with pagination
     */
    @Transactional(readOnly = true)
    public Page<ProductSummaryResponse> getProducts(
            String keyword,
            String categorySlug,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Pageable pageable
    ) {
        return productRepository.searchProducts(keyword, categorySlug, minPrice, maxPrice, pageable)
                .map(this::mapToSummary);
    }

    /**
     * Get featured products for homepage
     */
    @Transactional(readOnly = true)
    public List<ProductSummaryResponse> getFeaturedProducts() {
        return productRepository.findByFeaturedTrueAndActiveTrue().stream()
                .map(this::mapToSummary)
                .collect(Collectors.toList());
    }

    /**
     * Get single product detail by slug
     */
    @Transactional(readOnly = true)
    public ProductDetailResponse getProductBySlug(String slug) {
        Product product = productRepository.findBySlugAndActiveTrue(slug)
                .orElseThrow(() -> new IllegalArgumentException("Product not found with slug: " + slug));

        return mapToDetail(product);
    }

    /**
     * Get single product detail by ID
     */
    @Transactional(readOnly = true)
    public ProductDetailResponse getProductById(Long id) {
        Product product = productRepository.findById(id)
                .filter(Product::isActive)
                .orElseThrow(() -> new IllegalArgumentException("Product not found with id: " + id));

        return mapToDetail(product);
    }

    // Helper: Map to summary
    private ProductSummaryResponse mapToSummary(Product product) {
        String primaryImg = product.getImages().stream()
                .filter(ProductImage::isPrimary)
                .map(ProductImage::getImageUrl)
                .findFirst()
                .orElse(product.getImages().isEmpty() ? null : product.getImages().get(0).getImageUrl());

        boolean hasStock = product.getVariants().stream().anyMatch(ProductVariant::isAvailable);

        return ProductSummaryResponse.builder()
                .id(product.getId())
                .title(product.getTitle())
                .slug(product.getSlug())
                .brand(product.getBrand())
                .basePrice(product.getBasePrice())
                .primaryImageUrl(primaryImg)
                .averageRating(product.getAverageRating())
                .reviewCount(product.getReviewCount())
                .categoryName(product.getCategory().getName())
                .categorySlug(product.getCategory().getSlug())
                .inStock(hasStock)
                .build();
    }

    // Helper: Map to detail
    private ProductDetailResponse mapToDetail(Product product) {
        List<String> imageUrls = product.getImages().stream()
                .map(ProductImage::getImageUrl)
                .collect(Collectors.toList());

        List<ProductVariantResponse> variants = product.getVariants().stream()
                .map(v -> ProductVariantResponse.builder()
                        .id(v.getId())
                        .sku(v.getSku())
                        .size(v.getSize())
                        .color(v.getColor())
                        .price(v.getPrice())
                        .availableQuantity(v.getAvailableQuantity())
                        .isAvailable(v.isAvailable())
                        .build()
                )
                .collect(Collectors.toList());

        return ProductDetailResponse.builder()
                .id(product.getId())
                .title(product.getTitle())
                .slug(product.getSlug())
                .description(product.getDescription())
                .brand(product.getBrand())
                .basePrice(product.getBasePrice())
                .averageRating(product.getAverageRating())
                .reviewCount(product.getReviewCount())
                .categoryName(product.getCategory().getName())
                .categorySlug(product.getCategory().getSlug())
                .imageUrls(imageUrls)
                .variants(variants)
                .build();
    }
}