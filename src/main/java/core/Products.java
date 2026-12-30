package core;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.Set;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearer")
@RestController
@RequestMapping("/api/products")
@Transactional
class Products {
    private final ProductRepository products;
    private final Categories categories;

    Products(ProductRepository products, Categories categories) {
        this.products = products;
        this.categories = categories;
    }

    record Input(@NotBlank @Size(max = 255) String name,
                 @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal price,
                 @NotNull @Positive Long categoryId,
                 @NotNull @PositiveOrZero Integer stock) {}

    record Movement(@NotNull Integer delta) {}

    @GetMapping
    public PagedModel<Product> list(@RequestParam(required = false) @Positive Long categoryId,
                                    @RequestParam(required = false) @PositiveOrZero BigDecimal minPrice,
                                    @RequestParam(required = false) @PositiveOrZero BigDecimal maxPrice,
                                    @RequestParam(defaultValue = "0") @PositiveOrZero int page,
                                    @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
                                    @RequestParam(defaultValue = "id,asc") String sort) {
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Rango de precios inválido");
        }
        String[] parts = sort.split(",", -1);
        if (!Set.of("id", "name", "price", "stock").contains(parts[0]) || parts.length > 2
                || (parts.length == 2 && !parts[1].matches("(?i)asc|desc"))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Orden inválido");
        }
        Sort order = Sort.by(parts.length == 2 ? Sort.Direction.fromString(parts[1])
            : Sort.Direction.ASC, parts[0]).and(Sort.by("id"));
        Specification<Product> filter = Specification.unrestricted();
        if (categoryId != null) {
            filter = filter.and((root, query, cb) -> cb.equal(root.get("category").get("id"), categoryId));
        }
        if (minPrice != null) {
            filter = filter.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("price"), minPrice));
        }
        if (maxPrice != null) {
            filter = filter.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("price"), maxPrice));
        }
        return new PagedModel<>(products.findAll(filter, PageRequest.of(page, size, order)));
    }

    @GetMapping("/{id}")
    public Product get(@PathVariable Long id) {
        return products.findById(id).orElseThrow(this::missing);
    }

    private ApiException missing() {
        return new ApiException(HttpStatus.NOT_FOUND, "Producto inexistente");
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Product create(@Valid @RequestBody Input input) {
        return save(new Product(), input);
    }

    @PutMapping("/{id}")
    public Product update(@PathVariable Long id, @Valid @RequestBody Input input) {
        return save(products.findLockedById(id).orElseThrow(this::missing), input);
    }

    private Product save(Product product, Input input) {
        product.name = input.name().strip();
        product.price = input.price();
        product.category = categories.get(input.categoryId());
        product.stock = input.stock();
        return products.saveAndFlush(product);
    }

    @PatchMapping("/{id}/stock")
    public Product adjust(@PathVariable Long id, @Valid @RequestBody Movement movement) {
        Product product = products.findLockedById(id).orElseThrow(this::missing);
        long total = (long) product.stock + movement.delta();
        if (total < 0 || total > Integer.MAX_VALUE) {
            throw new ApiException(HttpStatus.CONFLICT, "Stock fuera del rango permitido");
        }
        product.stock = (int) total;
        return products.saveAndFlush(product);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        products.delete(products.findLockedById(id).orElseThrow(this::missing));
    }
}

