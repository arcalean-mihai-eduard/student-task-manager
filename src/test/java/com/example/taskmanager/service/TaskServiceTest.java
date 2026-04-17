package com.example.taskmanager.service;

import com.example.taskmanager.entity.Task;
import com.example.taskmanager.entity.User;
import com.example.taskmanager.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private UserService userService;

    @InjectMocks
    private TaskService taskService;

    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = new User("alice", "hashed_password", "ROLE_USER");
        try {
            var idField = User.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(testUser, 1L);
        } catch (Exception ignored) {}
    }

    @Test
    void createTask_shouldSaveTaskWithCorrectOwner() {
        when(userService.findByUsername("alice")).thenReturn(testUser);

        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Task result = taskService.createTask("Buy groceries", "Milk, eggs", "alice");

        assertEquals("Buy groceries", result.getTitle());
        assertEquals("Milk, eggs", result.getDescription());
        assertEquals(1L, result.getOwnerUserId());

        verify(taskRepository, times(1)).save(any(Task.class));
    }

    @Test
    void getTasksForUser_shouldReturnOnlyUserTasks() {
        when(userService.findByUsername("alice")).thenReturn(testUser);

        Task task1 = new Task("Task 1", "Desc 1", 1L);
        Task task2 = new Task("Task 2", "Desc 2", 1L);
        when(taskRepository.findByOwnerUserId(1L)).thenReturn(List.of(task1, task2));

        List<Task> tasks = taskService.getTasksForUser("alice");

        assertEquals(2, tasks.size());
        assertEquals("Task 1", tasks.get(0).getTitle());
    }

    @Test
    void deleteTask_shouldThrowWhenTaskNotFound() {
        when(taskRepository.existsById(99L)).thenReturn(false);

        assertThrows(IllegalArgumentException.class, () -> taskService.deleteTask(99L));
    }

    @Test
    void getAllTasks_shouldReturnAllTasks() {
        Task task1 = new Task("Task A", "Desc A", 1L);
        Task task2 = new Task("Task B", "Desc B", 2L);
        when(taskRepository.findAll()).thenReturn(List.of(task1, task2));

        List<Task> tasks = taskService.getAllTasks();

        assertEquals(2, tasks.size());
    }
}
