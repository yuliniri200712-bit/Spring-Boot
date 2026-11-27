package com.taskflow.api.repository;

import com.taskflow.api.model.Task;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class TaskRepositoryTest {

    @Autowired
    private TaskRepository taskRepository;

    @BeforeEach
    void setUp() {
        Task pending = new Task("Diseñar DTOs REST", "Records de Java");
        Task done = new Task("Configurar MySQL", "Conector J");
        done.setCompleted(true);
        taskRepository.saveAll(List.of(pending, done));
    }

    @Test
    void saveAssignsIdAndCreatedAtThroughPrePersist() {
        Task saved = taskRepository.save(new Task("Nueva", "Descripción"));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.isCompleted()).isFalse();
    }

    @Test
    void findByCompletedReturnsOnlyMatchingTasks() {
        assertThat(taskRepository.findByCompleted(true))
                .extracting(Task::getTitle)
                .containsExactly("Configurar MySQL");
        assertThat(taskRepository.findByCompleted(false))
                .extracting(Task::getTitle)
                .containsExactly("Diseñar DTOs REST");
    }

    @Test
    void findByTitleContainingIgnoreCaseMatchesPartialText() {
        assertThat(taskRepository.findByTitleContainingIgnoreCase("mysql"))
                .extracting(Task::getTitle)
                .containsExactly("Configurar MySQL");
        assertThat(taskRepository.findByTitleContainingIgnoreCase("inexistente")).isEmpty();
    }
}
