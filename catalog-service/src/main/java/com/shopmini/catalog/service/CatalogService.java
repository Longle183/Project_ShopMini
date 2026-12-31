package com.shopmini.catalog.service;

import com.shopmini.catalog.dto.BrandRequest;
import com.shopmini.catalog.dto.BrandResponse;
import com.shopmini.catalog.dto.CategoryRequest;
import com.shopmini.catalog.dto.CategoryResponse;
import com.shopmini.catalog.dto.PagedResponse;
import com.shopmini.catalog.dto.ProductDetailResponse;
import com.shopmini.catalog.dto.ProductDetailsJson;
import com.shopmini.catalog.dto.ProductRequest;
import com.shopmini.catalog.dto.ProductSummaryResponse;
import com.shopmini.catalog.dto.ProductVariantRequest;
import com.shopmini.catalog.dto.ProductVariantResponse;
import com.shopmini.catalog.entity.Brand;
import com.shopmini.catalog.entity.Category;
import com.shopmini.catalog.entity.Product;
import com.shopmini.catalog.entity.ProductVariant;
import com.shopmini.catalog.repository.BrandRepository;
import com.shopmini.catalog.repository.CategoryRepository;
import com.shopmini.catalog.repository.ProductRepository;
import com.shopmini.catalog.repository.ProductReviewRepository;
import com.shopmini.catalog.repository.ProductVariantRepository;
import com.shopmini.common.exception.AppException;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CatalogService {

    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;
    private final ProductReviewRepository reviewRepository;

    public CatalogService(
            CategoryRepository categoryRepository,
            BrandRepository brandRepository,
            ProductRepository productRepository,
            ProductVariantRepository variantRepository,
            ProductReviewRepository reviewRepository
    ) {
        this.categoryRepository = categoryRepository;
        this.brandRepository = brandRepository;
        this.productRepository = productRepository;
        this.variantRepository = variantRepository;
        this.reviewRepository = reviewRepository;
    }

    // --- Public queries ---

    @Transactional(readOnly = true)
    public List<CategoryResponse> getActiveCategories() {
        return categoryRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(CategoryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BrandResponse> getActiveBrands() {
        return brandRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(BrandResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public PagedResponse<ProductSummaryResponse> searchProducts(
            String keyword,
            Long categoryId,
            Long brandId,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            int page,
            int size
    ) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "id"));

        Specification<Product> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isTrue(root.get("active")));

            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern)
                ));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }
            if (brandId != null) {
                predicates.add(cb.equal(root.get("brand").get("id"), brandId));
            }
            if (minPrice != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("basePrice"), minPrice));
            }
            if (maxPrice != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("basePrice"), maxPrice));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<Product> result = productRepository.findAll(spec, pageable);
        List<Long> productIds = result.getContent().stream().map(Product::getId).toList();
        Map<Long, double[]> ratingMap = productIds.isEmpty()
                ? Map.of()
                : reviewRepository.aggregateRatingsByProductIds(productIds).stream()
                        .collect(Collectors.toMap(
                                row -> ((Number) row[0]).longValue(),
                                row -> new double[]{
                                        row[1] == null ? 0.0 : Math.round(((Number) row[1]).doubleValue() * 10.0) / 10.0,
                                        row[2] == null ? 0.0 : ((Number) row[2]).doubleValue()
                                }
                        ));
        return PagedResponse.from(result, p -> {
            double[] stats = ratingMap.get(p.getId());
            if (stats == null) {
                return ProductSummaryResponse.from(p, 0.0, 0L);
            }
            return ProductSummaryResponse.from(p, stats[0], (long) stats[1]);
        });
    }

    @Transactional(readOnly = true)
    public ProductDetailResponse getProductDetail(Long id) {
        Product product = productRepository.findWithDetailsById(id)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy sản phẩm với mã: " + id));
        return ProductDetailResponse.from(product);
    }

    // --- Admin Categories ---

    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {
        String slug = resolveSlug(request.slug(), request.name());
        if (categoryRepository.existsByNameIgnoreCase(request.name().trim()) || categoryRepository.existsBySlug(slug)) {
            throw AppException.conflict("Danh mục đã tồn tại");
        }
        Category category = new Category();
        category.setName(request.name().trim());
        category.setSlug(slug);
        category.setDescription(request.description());
        category.setImageUrl(request.imageUrl());
        category.setActive(request.active() == null || request.active());
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse updateCategory(Long id, CategoryRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy danh mục với mã: " + id));
        String slug = resolveSlug(request.slug(), request.name());
        if (!category.getSlug().equals(slug) && categoryRepository.existsBySlug(slug)) {
            throw AppException.conflict("Slug danh mục đã tồn tại");
        }
        category.setName(request.name().trim());
        category.setSlug(slug);
        category.setDescription(request.description());
        category.setImageUrl(request.imageUrl());
        if (request.active() != null) {
            category.setActive(request.active());
        }
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public void deleteCategory(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy danh mục với mã: " + id));
        category.setActive(false);
        categoryRepository.save(category);
    }

    // --- Admin Brands ---

    @Transactional
    public BrandResponse createBrand(BrandRequest request) {
        String slug = resolveSlug(request.slug(), request.name());
        if (brandRepository.existsByNameIgnoreCase(request.name().trim()) || brandRepository.existsBySlug(slug)) {
            throw AppException.conflict("Thương hiệu đã tồn tại");
        }
        Brand brand = new Brand();
        brand.setName(request.name().trim());
        brand.setSlug(slug);
        brand.setDescription(request.description());
        brand.setLogoUrl(request.logoUrl());
        brand.setActive(request.active() == null || request.active());
        return BrandResponse.from(brandRepository.save(brand));
    }

    @Transactional
    public BrandResponse updateBrand(Long id, BrandRequest request) {
        Brand brand = brandRepository.findById(id)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy thương hiệu với mã: " + id));
        String slug = resolveSlug(request.slug(), request.name());
        if (!brand.getSlug().equals(slug) && brandRepository.existsBySlug(slug)) {
            throw AppException.conflict("Slug thương hiệu đã tồn tại");
        }
        brand.setName(request.name().trim());
        brand.setSlug(slug);
        brand.setDescription(request.description());
        brand.setLogoUrl(request.logoUrl());
        if (request.active() != null) {
            brand.setActive(request.active());
        }
        return BrandResponse.from(brandRepository.save(brand));
    }

    @Transactional
    public void deleteBrand(Long id) {
        Brand brand = brandRepository.findById(id)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy thương hiệu với mã: " + id));
        brand.setActive(false);
        brandRepository.save(brand);
    }

    // --- Admin Products & Variants ---

    @Transactional
    public ProductDetailResponse createProduct(ProductRequest request) {
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> AppException.notFound("Không tìm thấy danh mục với mã: " + request.categoryId()));
        Brand brand = brandRepository.findById(request.brandId())
                .orElseThrow(() -> AppException.notFound("Không tìm thấy thương hiệu với mã: " + request.brandId()));

        String slug = resolveSlug(request.slug(), request.name());
        if (productRepository.existsBySlug(slug)) {
            throw AppException.conflict("Slug sản phẩm đã tồn tại");
        }

        Product product = new Product();
        product.setShopId(request.shopId() != null ? request.shopId() : 1L);
        product.setCategory(category);
        product.setBrand(brand);
        product.setName(request.name().trim());
        product.setSlug(slug);
        product.setDescription(request.description());
        product.setBasePrice(request.basePrice());
        String resolvedThumb = request.thumbnailUrl();
        if ((resolvedThumb == null || resolvedThumb.isBlank())
                && request.imageUrls() != null
                && !request.imageUrls().isEmpty()) {
            resolvedThumb = request.imageUrls().stream()
                    .filter(s -> s != null && !s.isBlank())
                    .map(String::trim)
                    .findFirst()
                    .orElse(null);
        }
        product.setThumbnailUrl(resolvedThumb);
        product.setImageUrlsJson(ProductDetailsJson.writeStrings(request.imageUrls()));
        product.setSpecificationsJson(ProductDetailsJson.writeSpecs(request.specifications()));
        product.setCommitmentsJson(ProductDetailsJson.writeStrings(request.commitments()));
        product.setHighlightsJson(ProductDetailsJson.writeStrings(request.highlights()));
        product.setPromotionsJson(ProductDetailsJson.writeStrings(request.promotions()));
        product.setActive(request.active() == null || request.active());

        if (request.variants() != null) {
            for (ProductVariantRequest vr : request.variants()) {
                if (variantRepository.existsBySku(vr.sku().trim())) {
                    throw AppException.conflict("SKU đã tồn tại: " + vr.sku());
                }
                product.addVariant(toNewVariant(vr));
            }
        }

        Product saved = productRepository.save(product);
        return ProductDetailResponse.from(saved);
    }

    @Transactional
    public ProductDetailResponse updateProduct(Long id, ProductRequest request) {
        Product product = productRepository.findWithDetailsById(id)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy sản phẩm với mã: " + id));
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> AppException.notFound("Không tìm thấy danh mục với mã: " + request.categoryId()));
        Brand brand = brandRepository.findById(request.brandId())
                .orElseThrow(() -> AppException.notFound("Không tìm thấy thương hiệu với mã: " + request.brandId()));

        String slug = resolveSlug(request.slug(), request.name());
        if (!product.getSlug().equals(slug) && productRepository.existsBySlug(slug)) {
            throw AppException.conflict("Slug sản phẩm đã tồn tại");
        }

        if (request.shopId() != null) {
            product.setShopId(request.shopId());
        }
        product.setCategory(category);
        product.setBrand(brand);
        product.setName(request.name().trim());
        product.setSlug(slug);
        product.setDescription(request.description());
        product.setBasePrice(request.basePrice());
        String resolvedThumb = request.thumbnailUrl();
        if ((resolvedThumb == null || resolvedThumb.isBlank())
                && request.imageUrls() != null
                && !request.imageUrls().isEmpty()) {
            resolvedThumb = request.imageUrls().stream()
                    .filter(s -> s != null && !s.isBlank())
                    .map(String::trim)
                    .findFirst()
                    .orElse(null);
        }
        product.setThumbnailUrl(resolvedThumb);
        if (request.imageUrls() != null) {
            product.setImageUrlsJson(ProductDetailsJson.writeStrings(request.imageUrls()));
        }
        if (request.specifications() != null) {
            product.setSpecificationsJson(ProductDetailsJson.writeSpecs(request.specifications()));
        }
        if (request.commitments() != null) {
            product.setCommitmentsJson(ProductDetailsJson.writeStrings(request.commitments()));
        }
        if (request.highlights() != null) {
            product.setHighlightsJson(ProductDetailsJson.writeStrings(request.highlights()));
        }
        if (request.promotions() != null) {
            product.setPromotionsJson(ProductDetailsJson.writeStrings(request.promotions()));
        }
        if (request.active() != null) {
            product.setActive(request.active());
        }

        if (request.variants() != null) {
            Map<Long, ProductVariant> existingById = product.getVariants().stream()
                    .filter(v -> v.getId() != null)
                    .collect(Collectors.toMap(ProductVariant::getId, Function.identity()));
            for (ProductVariantRequest vr : request.variants()) {
                if (vr.id() != null && existingById.containsKey(vr.id())) {
                    ProductVariant existing = existingById.get(vr.id());
                    String newSku = vr.sku().trim();
                    if (!existing.getSku().equals(newSku) && variantRepository.existsBySku(newSku)) {
                        throw AppException.conflict("SKU đã tồn tại: " + newSku);
                    }
                    if (vr.stockQuantity() < existing.getReservedQuantity()) {
                        throw AppException.conflict("Số lượng tồn kho mới (" + vr.stockQuantity()
                                + ") nhỏ hơn số lượng đang giữ chỗ (" + existing.getReservedQuantity() + ")");
                    }
                    existing.setSku(newSku);
                    existing.setVariantName(vr.variantName().trim());
                    existing.setAttributesJson(vr.attributesJson());
                    existing.setPrice(vr.price());
                    existing.setImageUrl(vr.imageUrl());
                    existing.setStockQuantity(vr.stockQuantity());
                    if (vr.active() != null) {
                        existing.setActive(vr.active());
                    }
                } else {
                    if (variantRepository.existsBySku(vr.sku().trim())) {
                        throw AppException.conflict("SKU đã tồn tại: " + vr.sku());
                    }
                    product.addVariant(toNewVariant(vr));
                }
            }
        }

        Product saved = productRepository.save(product);
        return ProductDetailResponse.from(saved);
    }

    @Transactional
    public void deleteProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy sản phẩm với mã: " + id));
        product.setActive(false);
        productRepository.save(product);
    }

    @Transactional
    public ProductVariantResponse updateVariantStock(Long variantId, int stockQuantity) {
        ProductVariant variant = variantRepository.findByIdForUpdate(variantId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy biến thể sản phẩm với mã: " + variantId));
        if (stockQuantity < variant.getReservedQuantity()) {
            throw AppException.conflict("Số lượng tồn kho mới (" + stockQuantity
                    + ") nhỏ hơn số lượng đang giữ chỗ (" + variant.getReservedQuantity() + ")");
        }
        variant.setStockQuantity(stockQuantity);
        return ProductVariantResponse.from(variantRepository.save(variant));
    }

    private ProductVariant toNewVariant(ProductVariantRequest vr) {
        ProductVariant variant = new ProductVariant();
        variant.setSku(vr.sku().trim());
        variant.setVariantName(vr.variantName().trim());
        variant.setAttributesJson(vr.attributesJson());
        variant.setPrice(vr.price());
        variant.setImageUrl(vr.imageUrl());
        variant.setStockQuantity(vr.stockQuantity());
        variant.setReservedQuantity(0);
        variant.setActive(vr.active() == null || vr.active());
        return variant;
    }

    private String resolveSlug(String providedSlug, String name) {
        String source = (providedSlug != null && !providedSlug.isBlank()) ? providedSlug : name;
        String normalized = Normalizer.normalize(source.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .replace('đ', 'd')
                .replace('Đ', 'd')
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
        return normalized.isBlank() ? "item" : normalized;
    }
}
