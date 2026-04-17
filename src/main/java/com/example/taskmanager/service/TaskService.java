package com.example.taskmanager.service;

import com.example.taskmanager.entity.Task;
import com.example.taskmanager.entity.User;
import com.example.taskmanager.repository.TaskRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final UserService userService;

    public TaskService(TaskRepository taskRepository, UserService userService) {
        this.taskRepository = taskRepository;
        this.userService = userService;
    }

    public Task createTask(String title, String description, String ownerUsername) {
        User owner = userService.findByUsername(ownerUsername);
        Task task = new Task(title, description, owner.getId());
        return taskRepository.save(task);
    }

    public List<Task> getTasksForUser(String username) {
        User user = userService.findByUsername(username);
        return taskRepository.findByOwnerUserId(user.getId());
    }

    public List<Task> getAllTasks() {
        return taskRepository.findAll();
    }

    public void deleteTask(Long taskId) {
        if (!taskRepository.existsById(taskId)) {
            throw new IllegalArgumentException("Task not found: " + taskId);
        }
        taskRepository.deleteById(taskId);
    }
}
