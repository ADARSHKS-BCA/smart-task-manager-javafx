package com.smarttask.repository;

import com.smarttask.model.Task;
import com.smarttask.util.JsonUtil;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Repository for persisting Task objects to a local JSON file.
 * Demonstrates File I/O and separation of data access from business logic.
 */
public class TaskRepository {

    private static final String DATA_FILE = "tasks.json";
    private final Path dataPath;
    private List<Task> tasks;

    public TaskRepository() {
        this.dataPath = Paths.get(System.getProperty("user.dir"), DATA_FILE);
        this.tasks = new ArrayList<>();
        load();
    }

    // ─── CRUD Operations ────────────────────────────────────────────

    /**
     * Returns an immutable copy of all tasks.
     */
    public List<Task> findAll() {
        return new ArrayList<>(tasks);
    }

    /**
     * Finds a task by its ID.
     */
    public Optional<Task> findById(String id) {
        return tasks.stream()
                .filter(t -> t.getId().equals(id))
                .findFirst();
    }

    /**
     * Adds a new task and auto-saves.
     */
    public void save(Task task) {
        tasks.add(task);
        persist();
    }

    /**
     * Updates an existing task (matched by ID) and auto-saves.
     */
    public void update(Task updated) {
        for (int i = 0; i < tasks.size(); i++) {
            if (tasks.get(i).getId().equals(updated.getId())) {
                tasks.set(i, updated);
                persist();
                return;
            }
        }
    }

    /**
     * Deletes a task by ID and auto-saves.
     */
    public void delete(String id) {
        tasks.removeIf(t -> t.getId().equals(id));
        persist();
    }

    // ─── Persistence Helpers ────────────────────────────────────────

    /**
     * Loads tasks from the JSON file at startup.
     */
    private void load() {
        try {
            tasks = JsonUtil.loadTasks(dataPath);
            System.out.println("[TaskRepository] Loaded " + tasks.size() + " tasks from " + dataPath);
        } catch (IOException e) {
            System.err.println("[TaskRepository] Failed to load tasks: " + e.getMessage());
            tasks = new ArrayList<>();
        }
    }

    /**
     * Persists the current task list to the JSON file.
     */
    private void persist() {
        try {
            JsonUtil.saveTasks(tasks, dataPath);
        } catch (IOException e) {
            System.err.println("[TaskRepository] Failed to save tasks: " + e.getMessage());
        }
    }
}
