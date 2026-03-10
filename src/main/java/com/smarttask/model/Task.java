package com.smarttask.model;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * Task model representing a single task in the Smart Task Manager.
 * Demonstrates JavaBean conventions with getters/setters.
 */
public class Task {

    /**
     * Priority levels for tasks.
     */
    public enum Priority {
        HIGH, MEDIUM, LOW;

        /**
         * Returns the numeric weight for sorting (lower = higher priority).
         */
        public int getWeight() {
            return switch (this) {
                case HIGH -> 1;
                case MEDIUM -> 2;
                case LOW -> 3;
            };
        }
    }

    /**
     * Status of a task.
     */
    public enum Status {
        PENDING, COMPLETED
    }

    /**
     * Category/tag for organizing tasks.
     */
    public enum Category {
        WORK, PERSONAL, STUDY, OTHER
    }

    private String id;
    private String title;
    private String description;
    private Priority priority;
    private Category category;
    private LocalDateTime deadline;
    private Status status;
    private LocalDateTime createdTimestamp;

    /**
     * Default constructor – generates a new UUID and sets defaults.
     */
    public Task() {
        this.id = UUID.randomUUID().toString();
        this.priority = Priority.MEDIUM;
        this.category = Category.OTHER;
        this.status = Status.PENDING;
        this.createdTimestamp = LocalDateTime.now();
    }

    /**
     * Full constructor.
     */
    public Task(String title, String description, Priority priority, LocalDateTime deadline) {
        this();
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.deadline = deadline;
    }

    // ─── Getters & Setters ──────────────────────────────────────────

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Priority getPriority() {
        return priority;
    }

    public void setPriority(Priority priority) {
        this.priority = priority;
    }

    public LocalDateTime getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDateTime deadline) {
        this.deadline = deadline;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public LocalDateTime getCreatedTimestamp() {
        return createdTimestamp;
    }

    public void setCreatedTimestamp(LocalDateTime createdTimestamp) {
        this.createdTimestamp = createdTimestamp;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    // ─── Utility Methods ────────────────────────────────────────────

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Task task = (Task) o;
        return Objects.equals(id, task.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Task{" +
                "id='" + id + '\'' +
                ", title='" + title + '\'' +
                ", priority=" + priority +
                ", category=" + category +
                ", deadline=" + deadline +
                ", status=" + status +
                '}';
    }
}
