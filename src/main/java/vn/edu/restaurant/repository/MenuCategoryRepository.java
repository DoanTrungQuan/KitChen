package vn.edu.restaurant.repository;

import vn.edu.restaurant.domain.MenuCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface MenuCategoryRepository extends JpaRepository<MenuCategory, Long> {
    List<MenuCategory> findAllByOrderBySortOrderAscNameAsc();
    Optional<MenuCategory> findByName(String name);
}
