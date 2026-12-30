package core;

import org.springframework.data.jpa.repository.*;
import java.util.Optional;

interface CategoryRepository extends JpaRepository<Category, Long> {
    boolean existsByName(String name);
}
