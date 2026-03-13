package org.example.catalog;

import jakarta.validation.Valid;
import org.example.common.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ProductController {

    private final CatalogService catalogService;

    public ProductController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/products")
    public ApiResponse<List<ProductDtos.ProductView>> products(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "false") boolean includeInactive
    ) {
        return ApiResponse.success(catalogService.listProducts(keyword, includeInactive));
    }

    @GetMapping("/products/{id}")
    public ApiResponse<ProductDtos.ProductView> product(@PathVariable Long id) {
        return ApiResponse.success(catalogService.getProduct(id));
    }

    @PostMapping("/admin/products")
    public ApiResponse<ProductDtos.ProductView> createProduct(
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody ProductDtos.ProductUpsertRequest request
    ) {
        return ApiResponse.success(catalogService.upsertProduct(authorization, null, request));
    }

    @PutMapping("/admin/products/{id}")
    public ApiResponse<ProductDtos.ProductView> updateProduct(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id,
            @Valid @RequestBody ProductDtos.ProductUpsertRequest request
    ) {
        return ApiResponse.success(catalogService.upsertProduct(authorization, id, request));
    }

    @PostMapping("/admin/products/{id}/stock-adjust")
    public ApiResponse<ProductDtos.ProductView> adjustStock(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id,
            @Valid @RequestBody ProductDtos.StockAdjustRequest request
    ) {
        return ApiResponse.success(catalogService.adjustStock(authorization, id, request));
    }
}
