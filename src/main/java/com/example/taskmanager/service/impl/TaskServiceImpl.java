package com.example.taskmanager.service.impl;

import com.example.taskmanager.dto.ApiResponse;
import com.example.taskmanager.dto.TaskDTO;
import com.example.taskmanager.enums.Category;
import com.example.taskmanager.exceptions.BadRequestException;
import com.example.taskmanager.exceptions.NotFoundException;
import com.example.taskmanager.model.Task;
import com.example.taskmanager.model.User;
import com.example.taskmanager.repository.TaskRepository;
import com.example.taskmanager.repository.UserRepository;
import com.example.taskmanager.service.TaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;

    @Override
    public ApiResponse<TaskDTO> createTask(TaskDTO taskRequest, String userEmail) {

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new NotFoundException("User with email " + userEmail + " not found"));

        Task task = new Task();
        task.setTitle(taskRequest.getTitle());
        task.setDescription(taskRequest.getDescription());
        task.setCategory(taskRequest.getCategory() != null ? taskRequest.getCategory() : Category.PERSONAL);
        task.setUser(user);

        Task savedTask = taskRepository.save(task);
        TaskDTO savedTaskDTO = mapToTaskDTO(savedTask);

        return new ApiResponse<>(200, "Task created successfully", savedTaskDTO);
    }

    @Override
    public ApiResponse<List<TaskDTO>> getTasksByUserAndCategory(String userEmail, Category category) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(()-> new NotFoundException("User with email " + userEmail + " not found"));

        List<Task> tasks;
        if (category != null){
            tasks = taskRepository.findByUserAndCategory(user, category);
        } else {
            tasks = taskRepository.findByUser(user);
        }

        List<TaskDTO> taskDTOS = tasks.stream()
                .map(this::mapToTaskDTO)
                .toList();

        String message = (category != null) ? "Task retrieved successfully " + category : "All tasks retrieved successfully";

        return new ApiResponse<>(200, message, taskDTOS);
    }

    @Override
    public ApiResponse<String> deleteTask(Long id, String userEmail) {

        if (!taskRepository.existsById(id)) throw new NotFoundException("Task with id " + id + " not found");

        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Task with id " + id + " not found"));

        if (!task.getUser().getEmail().equals(userEmail)) throw new BadRequestException("You are not authorized to perform this action");


        taskRepository.deleteById(id);
        return new ApiResponse<>(204, "Task deleted successfully", null);
    }

    @Override
    public ApiResponse<TaskDTO> toggleTaskCompletion(Long id, String userEmail) {

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new NotFoundException("User with email " + userEmail + " not found"));

        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Task with id " + id + " not found"));

        if (!task.getUser().getEmail().equals(userEmail)) throw new BadRequestException("You are not authorized to perform this action");

        task.setCompleted(!task.isCompleted());
        Task updatedTask = taskRepository.save(task);
        String status = updatedTask.isCompleted() ? "Completed" : "Pending";

        return new ApiResponse<>(200, "Task marked as " + status, mapToTaskDTO(updatedTask));
    }

    private TaskDTO mapToTaskDTO(Task task) {
        TaskDTO taskDTO = new TaskDTO();
        taskDTO.setId(task.getId());
        taskDTO.setTitle(task.getTitle());
        taskDTO.setDescription(task.getDescription());
        taskDTO.setCategory(task.getCategory());
        taskDTO.setCompleted(task.isCompleted());
        return taskDTO;
    }
}
