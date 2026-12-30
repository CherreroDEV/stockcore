package core;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearer")
@RestController
@RequestMapping("/api/categories")
@Transactional
class Categories {
    private final CategoryRepository categories;

    Categories(CategoryRepository categories) {
        this.categories = categories;
    }

    record Input(@NotBlank @Size(max = 255) String name) {}

    @GetMapping
    public List<Category> list() {
        return categories.findAll();
    }

    @GetMapping("/{id}")
    public Category get(@PathVariable Long id) {
        return categories.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Categoría inexistente"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Category create(@Valid @RequestBody Input input) {
        return save(new Category(), input);
    }

    @PutMapping("/{id}")
    public Category update(@PathVariable Long id, @Valid @RequestBody Input input) {
        return save(get(id), input);
    }

    private Category save(Category category, Input input) {
        category.name = input.name().strip();
        return categories.save(category);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        categories.delete(get(id));
    }
}

