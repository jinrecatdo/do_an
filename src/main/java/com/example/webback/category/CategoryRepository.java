package com.example.webback.category;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    boolean existsByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    List<Category> findAllByIsActiveTrueOrderBySortOrderAscIdAsc();

    @Query("""
            SELECT c FROM Category c
            WHERE (:isActive IS NULL OR c.isActive = :isActive)
              AND (:keyword IS NULL OR :keyword = ''
                   OR LOWER(c.name) LIKE LOWER(CONCAT('%', :keyword, '%')))
            ORDER BY c.sortOrder ASC, c.id ASC
            """)
    List<Category> searchCategories(
            @Param("isActive") Boolean isActive,
            @Param("keyword") String keyword
    );
}
