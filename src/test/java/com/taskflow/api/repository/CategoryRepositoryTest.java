package com.taskflow.api.repository;

import com.taskflow.api.model.Category;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class CategoryRepositoryTest {

    @Autowired
    private CategoryRepository categoryRepository;

    @Test
    void existsByNameIgnoreCaseIgnoresUpperAndLowerCase() {
        categoryRepository.save(new Category("Trabajo", "Proyectos laborales y entregables"));

        assertThat(categoryRepository.existsByNameIgnoreCase("Trabajo")).isTrue();
        assertThat(categoryRepository.existsByNameIgnoreCase("TRABAJO")).isTrue();
        assertThat(categoryRepository.existsByNameIgnoreCase("trabajo")).isTrue();
        assertThat(categoryRepository.existsByNameIgnoreCase("Personal")).isFalse();
    }
}
