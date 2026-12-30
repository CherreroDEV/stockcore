package core;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class DataSeeder implements CommandLineRunner {
    private final CategoryRepository categories;
    private final ProductRepository products;
    private final AccountRepository accounts;

    DataSeeder(CategoryRepository categories, ProductRepository products, AccountRepository accounts) {
        this.categories = categories;
        this.products = products;
        this.accounts = accounts;
    }

    @Override
    @Transactional
    public void run(String... args) {
        for (String username : List.of("ana", "luis")) {
            Account account = new Account();
            account.username = username;
            account.hash = new BCryptPasswordEncoder().encode("StockDemo21!");
            accounts.save(account);
        }
        seed("Oficina", List.of("Cuaderno", "Bolígrafo", "Carpeta", "Grapadora", "Agenda"));
        seed("Informática", List.of("Ratón", "Teclado", "Monitor", "Webcam", "Altavoz"));
        seed("Almacén", List.of("Caja", "Cinta", "Etiqueta", "Báscula", "Estante"));
    }

    private void seed(String name, List<String> names) {
        Category category = new Category();
        category.name = name;
        categories.save(category);
        int index = 1;
        for (String item : names) {
            Product product = new Product();
            product.name = item;
            product.category = category;
            product.price = BigDecimal.valueOf(index * 5L);
            product.stock = index++ * 10;
            products.save(product);
        }
    }
}

