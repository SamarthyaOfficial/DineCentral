package com.dinecentral.menu;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    // Derived query: Spring builds "SELECT ... ORDER BY sort_order ASC" from the method name.
    List<Category> findAllByOrderBySortOrderAsc();
}
