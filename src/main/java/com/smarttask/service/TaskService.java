package com.smarttask.service;

import com.smarttask.model.Task;
import com.smarttask.model.Task.Category;
import com.smarttask.model.Task.Priority;
import com.smarttask.model.Task.Status;
import com.smarttask.repository.TaskRepository;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service layer for Task business logic.
 * Demonstrates: PriorityQueue, Comparator, Streams API, Lambda expressions,
 * and ObservableList for JavaFX binding.
 */
public class TaskService {

    private final TaskRepository repository;
    private final ObservableList<Task> observableTasks;

    /**
     * Comparator that sorts by priority weight (HIGH first), then by deadline (earliest first).
     */
    public static final Comparator<Task> PRIORITY_THEN_DEADLINE = Comparator
            .comparingInt((Task t) -> t.getPriority().getWeight())
            .thenComparing(t -> t.getDeadline() != null ? t.getDeadline() : LocalDateTime.MAX);

    public TaskService(TaskRepository repository) {
        this.repository = repository;
        this.observableTasks = FXCollections.observableArrayList(repository.findAll());
        sortTasks();
    }

    // ─── Observable List for JavaFX Binding ─────────────────────────

    /**
     * Returns the observable list that the TableView binds to.
     */
    public ObservableList<Task> getObservableTasks() {
        return observableTasks;
    }

    // ─── CRUD Operations ────────────────────────────────────────────

    /**
     * Adds a new task.
     */
    public void addTask(Task task) {
        repository.save(task);
        refreshAndSort();
    }

    /**
     * Updates an existing task.
     */
    public void updateTask(Task task) {
        repository.update(task);
        refreshAndSort();
    }

    /**
     * Deletes a task by ID.
     */
    public void deleteTask(String id) {
        repository.delete(id);
        refreshAndSort();
    }

    /**
     * Marks a task as completed.
     */
    public void markCompleted(String id) {
        repository.findById(id).ifPresent(task -> {
            task.setStatus(Status.COMPLETED);
            repository.update(task);
            refreshAndSort();
        });
    }

    // ─── Priority-Based Sorting (PriorityQueue Demo) ────────────────

    /**
     * Returns all tasks sorted using a PriorityQueue (demonstrates PriorityQueue usage).
     */
    public List<Task> getTasksSortedByPriority() {
        PriorityQueue<Task> pq = new PriorityQueue<>(PRIORITY_THEN_DEADLINE);
        pq.addAll(repository.findAll());

        List<Task> sorted = new ArrayList<>();
        while (!pq.isEmpty()) {
            sorted.add(pq.poll());
        }
        return sorted;
    }

    // ─── Filtering (Streams API + Lambdas) ──────────────────────────

    /**
     * Returns all tasks from the repository.
     */
    public List<Task> getAllTasks() {
        return repository.findAll();
    }

    /**
     * Filters tasks by priority using Streams API.
     */
    public List<Task> filterByPriority(Priority priority) {
        return repository.findAll().stream()
                .filter(t -> t.getPriority() == priority)
                .sorted(PRIORITY_THEN_DEADLINE)
                .collect(Collectors.toList());
    }

    /**
     * Filters tasks by completion status using Streams API.
     */
    public List<Task> filterByStatus(Status status) {
        return repository.findAll().stream()
                .filter(t -> t.getStatus() == status)
                .sorted(PRIORITY_THEN_DEADLINE)
                .collect(Collectors.toList());
    }

    /**
     * Filters tasks by deadline date using Streams API.
     */
    public List<Task> filterByDeadline(LocalDate date) {
        return repository.findAll().stream()
                .filter(t -> t.getDeadline() != null && t.getDeadline().toLocalDate().equals(date))
                .sorted(PRIORITY_THEN_DEADLINE)
                .collect(Collectors.toList());
    }

    /**
     * Combined filter – any parameter can be null to skip that filter.
     */
    public List<Task> filterTasks(Priority priority, Status status, LocalDate deadline, Category category) {
        return repository.findAll().stream()
                .filter(t -> priority == null || t.getPriority() == priority)
                .filter(t -> status == null || t.getStatus() == status)
                .filter(t -> deadline == null || (t.getDeadline() != null && t.getDeadline().toLocalDate().equals(deadline)))
                .filter(t -> category == null || t.getCategory() == category)
                .sorted(PRIORITY_THEN_DEADLINE)
                .collect(Collectors.toList());
    }

    // ─── Internal Helpers ───────────────────────────────────────────

    /**
     * Refreshes the observable list from the repository and sorts.
     */
    private void refreshAndSort() {
        observableTasks.setAll(repository.findAll());
        sortTasks();
    }

    /**
     * Sorts the observable list in place using the priority+deadline comparator.
     */
    private void sortTasks() {
        FXCollections.sort(observableTasks, PRIORITY_THEN_DEADLINE);
    }
}
