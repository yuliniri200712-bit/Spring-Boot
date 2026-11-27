package com.taskflow.api.repository;

import com.taskflow.api.model.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

    // Derived Query Method: SELECT COUNT(*) > 0 ... WHERE UPPER(name) = UPPER(?)
    boolean existsByNameIgnoreCase(String name);
}
