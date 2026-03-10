package com.smarttask.service;

import com.smarttask.model.Task;
import com.smarttask.model.Task.Status;

import javafx.application.Platform;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Background reminder service that monitors task deadlines.
 * Demonstrates: ScheduledExecutorService, Runnable, thread-safe collections,
 * Platform.runLater() for JavaFX thread safety.
 */
public class ReminderService {

    private static final long CHECK_INTERVAL_SECONDS = 30;
    private static final long REMINDER_THRESHOLD_MINUTES = 60; // 1 hour

    private final ScheduledExecutorService scheduler;
    private final CopyOnWriteArrayList<Task> taskList;
    private final ConcurrentHashMap<String, Boolean> notifiedTasks;
    private Consumer<List<Task>> onReminder;

    public ReminderService() {
        // Single-threaded scheduled executor for periodic checks
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "ReminderService-Thread");
            t.setDaemon(true); // daemon thread so JVM can exit
            return t;
        });
        this.taskList = new CopyOnWriteArrayList<>();
        this.notifiedTasks = new ConcurrentHashMap<>();
    }

    /**
     * Sets the callback that is invoked on the JavaFX Application Thread
     * when tasks are approaching their deadline.
     *
     * @param onReminder consumer that receives the list of approaching-deadline tasks
     */
    public void setOnReminder(Consumer<List<Task>> onReminder) {
        this.onReminder = onReminder;
    }

    /**
     * Updates the thread-safe task list with the latest data.
     * Called by the controller whenever tasks change.
     */
    public void updateTasks(List<Task> tasks) {
        taskList.clear();
        taskList.addAll(tasks);
    }

    /**
     * Starts the background monitoring.
     * Checks every 30 seconds for tasks with deadlines within the next hour.
     */
    public void start() {
        Runnable checkTask = () -> {
            try {
                LocalDateTime now = LocalDateTime.now();

                // Use Streams to filter pending tasks approaching deadline
                List<Task> approaching = taskList.stream()
                        .filter(t -> t.getStatus() == Status.PENDING)
                        .filter(t -> t.getDeadline() != null)
                        .filter(t -> {
                            long minutesUntil = ChronoUnit.MINUTES.between(now, t.getDeadline());
                            return minutesUntil >= 0 && minutesUntil <= REMINDER_THRESHOLD_MINUTES;
                        })
                        .filter(t -> !notifiedTasks.containsKey(t.getId()))
                        .collect(Collectors.toList());

                if (!approaching.isEmpty() && onReminder != null) {
                    // Mark as notified so we don't spam
                    approaching.forEach(t -> notifiedTasks.put(t.getId(), true));

                    // Post to the JavaFX Application Thread
                    Platform.runLater(() -> onReminder.accept(approaching));
                }

                System.out.println("[ReminderService] Checked " + taskList.size()
                        + " tasks, " + approaching.size() + " approaching deadline.");
            } catch (Exception e) {
                System.err.println("[ReminderService] Error during check: " + e.getMessage());
            }
        };

        scheduler.scheduleAtFixedRate(checkTask, 5, CHECK_INTERVAL_SECONDS, TimeUnit.SECONDS);
        System.out.println("[ReminderService] Started – checking every " + CHECK_INTERVAL_SECONDS + "s");
    }

    /**
     * Clears the notification cache for a task (so it can be reminded again, e.g. after editing).
     */
    public void clearNotification(String taskId) {
        notifiedTasks.remove(taskId);
    }

    /**
     * Shuts down the scheduler gracefully.
     */
    public void stop() {
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
        System.out.println("[ReminderService] Stopped.");
    }
}
