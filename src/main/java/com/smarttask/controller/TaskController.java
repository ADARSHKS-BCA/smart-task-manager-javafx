package com.smarttask.controller;

import com.smarttask.model.Task;
import com.smarttask.model.Task.Category;
import com.smarttask.model.Task.Priority;
import com.smarttask.model.Task.Status;
import com.smarttask.repository.TaskRepository;
import com.smarttask.service.ReminderService;
import com.smarttask.service.TaskService;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.chart.PieChart;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * JavaFX controller for the main dashboard view.
 * Demonstrates: FXML binding, event-driven UI, lambda expressions, MVC pattern,
 * PieChart data aggregation, conditional row styling, and dynamic CSS swapping.
 */
public class TaskController {

    // ─── FXML Injected Fields ───────────────────────────────────────

    @FXML private TableView<Task> taskTable;
    @FXML private TableColumn<Task, String> colTitle;
    @FXML private TableColumn<Task, String> colCategory;
    @FXML private TableColumn<Task, String> colPriority;
    @FXML private TableColumn<Task, String> colDeadline;
    @FXML private TableColumn<Task, String> colStatus;
    @FXML private TableColumn<Task, String> colCreated;

    @FXML private ComboBox<String> filterPriorityCombo;
    @FXML private ComboBox<String> filterStatusCombo;
    @FXML private ComboBox<String> filterCategoryCombo;
    @FXML private DatePicker filterDeadlinePicker;

    @FXML private Label taskCountLabel;
    @FXML private Label clockLabel;
    @FXML private Button themeToggleBtn;

    @FXML private PieChart statusPieChart;
    @FXML private PieChart categoryPieChart;

    // ─── Services & State ───────────────────────────────────────────

    private TaskService taskService;
    private ReminderService reminderService;
    private boolean isDarkMode = true;

    private static final DateTimeFormatter DT_FORMAT = DateTimeFormatter.ofPattern("MMM dd, yyyy  hh:mm a");
    private static final DateTimeFormatter CLOCK_FORMAT = DateTimeFormatter.ofPattern("EEE, MMM dd yyyy  •  hh:mm:ss a");

    // Category badge colors
    private static final Map<String, String> CATEGORY_COLORS = Map.of(
            "WORK", "#6c5ce7",
            "PERSONAL", "#00b894",
            "STUDY", "#fdcb6e",
            "OTHER", "#74b9ff"
    );

    // ─── Initialization ─────────────────────────────────────────────

    @FXML
    public void initialize() {
        TaskRepository repository = new TaskRepository();
        taskService = new TaskService(repository);
        reminderService = new ReminderService();

        setupTableColumns();
        setupFilterCombos();
        setupClock();
        setupReminder();

        taskTable.setItems(taskService.getObservableTasks());
        updateTaskCount();
        updateCharts();

        taskService.getObservableTasks().addListener(
                (javafx.collections.ListChangeListener<Task>) change -> {
                    updateTaskCount();
                    updateCharts();
                });
    }

    /**
     * Configures table columns with cell value factories, custom cell factories
     * for priority/status/category coloring, and overdue row highlighting.
     */
    private void setupTableColumns() {
        colTitle.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getTitle()));

        colCategory.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getCategory() != null
                        ? data.getValue().getCategory().name() : "OTHER"));

        colPriority.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getPriority().name()));

        colDeadline.setCellValueFactory(data -> {
            LocalDateTime dl = data.getValue().getDeadline();
            return new SimpleStringProperty(dl != null ? dl.format(DT_FORMAT) : "—");
        });

        colStatus.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getStatus().name()));

        colCreated.setCellValueFactory(data -> {
            LocalDateTime ts = data.getValue().getCreatedTimestamp();
            return new SimpleStringProperty(ts != null ? ts.format(DT_FORMAT) : "—");
        });

        // ─── Category column – color-coded badges ───────────────
        colCategory.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    setStyle("");
                } else {
                    Label badge = new Label(item);
                    String color = CATEGORY_COLORS.getOrDefault(item, "#74b9ff");
                    badge.setStyle(
                            "-fx-background-color: " + color + "22;" +
                            "-fx-text-fill: " + color + ";" +
                            "-fx-padding: 3 10;" +
                            "-fx-background-radius: 12;" +
                            "-fx-font-size: 11px;" +
                            "-fx-font-weight: bold;"
                    );
                    setGraphic(badge);
                    setText(null);
                }
            }
        });

        // ─── Priority column coloring ───────────────────────────
        colPriority.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText("● " + item);
                    String color = switch (item) {
                        case "HIGH" -> "#ff6b6b";
                        case "MEDIUM" -> "#feca57";
                        case "LOW" -> "#48dbfb";
                        default -> "#ced4da";
                    };
                    setStyle("-fx-text-fill: " + color + "; -fx-font-weight: bold;");
                }
            }
        });

        // ─── Status column coloring ─────────────────────────────
        colStatus.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    boolean completed = "COMPLETED".equals(item);
                    setText(completed ? "✓ Completed" : "◌ Pending");
                    setStyle("-fx-text-fill: " + (completed ? "#00b894" : "#feca57") + ";");
                }
            }
        });

        taskTable.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

        // ─── Overdue row highlighting ───────────────────────────
        taskTable.setRowFactory(tv -> {
            TableRow<Task> row = new TableRow<>() {
                @Override
                protected void updateItem(Task task, boolean empty) {
                    super.updateItem(task, empty);
                    getStyleClass().removeAll("row-overdue");
                    if (!empty && task != null) {
                        // Check overdue: deadline in the past AND not completed
                        if (task.getDeadline() != null
                                && task.getDeadline().isBefore(LocalDateTime.now())
                                && task.getStatus() == Status.PENDING) {
                            if (!getStyleClass().contains("row-overdue")) {
                                getStyleClass().add("row-overdue");
                            }
                        }
                        // Tooltip
                        if (task.getDescription() != null && !task.getDescription().isBlank()) {
                            setTooltip(new Tooltip(task.getDescription()));
                        } else {
                            setTooltip(null);
                        }
                    } else {
                        setTooltip(null);
                    }
                }
            };
            return row;
        });
    }

    /**
     * Populates filter combo boxes.
     */
    private void setupFilterCombos() {
        filterPriorityCombo.setItems(FXCollections.observableArrayList("All", "HIGH", "MEDIUM", "LOW"));
        filterStatusCombo.setItems(FXCollections.observableArrayList("All", "PENDING", "COMPLETED"));
        filterCategoryCombo.setItems(FXCollections.observableArrayList("All", "WORK", "PERSONAL", "STUDY", "OTHER"));
    }

    /**
     * Starts a real-time clock label in the header.
     */
    private void setupClock() {
        Timeline clock = new Timeline(new KeyFrame(Duration.seconds(1), e ->
                clockLabel.setText(LocalDateTime.now().format(CLOCK_FORMAT))
        ));
        clock.setCycleCount(Timeline.INDEFINITE);
        clock.play();
    }

    /**
     * Starts the reminder service.
     */
    private void setupReminder() {
        reminderService.setOnReminder(this::showReminderAlert);
        reminderService.updateTasks(taskService.getAllTasks());
        reminderService.start();
    }

    // ─── Charts (Streams API Aggregation) ───────────────────────────

    /**
     * Updates both PieCharts using Streams API for data aggregation.
     */
    private void updateCharts() {
        List<Task> all = taskService.getAllTasks();

        // Status chart
        long completed = all.stream().filter(t -> t.getStatus() == Status.COMPLETED).count();
        long pending = all.stream().filter(t -> t.getStatus() == Status.PENDING).count();
        long overdue = all.stream().filter(t ->
                t.getStatus() == Status.PENDING
                        && t.getDeadline() != null
                        && t.getDeadline().isBefore(LocalDateTime.now())
        ).count();
        long onTrack = pending - overdue;

        statusPieChart.setData(FXCollections.observableArrayList(
                new PieChart.Data("Completed (" + completed + ")", completed),
                new PieChart.Data("On Track (" + onTrack + ")", Math.max(onTrack, 0)),
                new PieChart.Data("Overdue (" + overdue + ")", overdue)
        ));
        statusPieChart.setTitle("Status");

        // Category chart
        Map<Category, Long> categoryCounts = all.stream()
                .collect(Collectors.groupingBy(
                        t -> t.getCategory() != null ? t.getCategory() : Category.OTHER,
                        Collectors.counting()
                ));

        categoryPieChart.setData(FXCollections.observableArrayList(
                categoryCounts.entrySet().stream()
                        .map(e -> new PieChart.Data(e.getKey().name() + " (" + e.getValue() + ")", e.getValue()))
                        .collect(Collectors.toList())
        ));
        categoryPieChart.setTitle("Categories");
    }

    // ─── Theme Toggle ───────────────────────────────────────────────

    @FXML
    private void handleToggleTheme() {
        var scene = taskTable.getScene();
        var stylesheets = scene.getStylesheets();

        if (isDarkMode) {
            // Switch to light
            stylesheets.clear();
            try {
                stylesheets.add(getClass().getResource("/com/smarttask/view/styles.css").toExternalForm());
                stylesheets.add(getClass().getResource("/com/smarttask/view/light-theme.css").toExternalForm());
            } catch (Exception e) {
                System.err.println("Could not load light theme: " + e.getMessage());
            }
            themeToggleBtn.setText("🌙 Dark");
        } else {
            // Switch to dark
            stylesheets.clear();
            stylesheets.add(getClass().getResource("/com/smarttask/view/styles.css").toExternalForm());
            themeToggleBtn.setText("☀ Light");
        }
        isDarkMode = !isDarkMode;
    }

    // ─── Event Handlers ─────────────────────────────────────────────

    @FXML
    private void handleAddTask() {
        Optional<Task> result = showTaskDialog(null);
        result.ifPresent(task -> {
            taskService.addTask(task);
            reminderService.updateTasks(taskService.getAllTasks());
        });
    }

    @FXML
    private void handleEditTask() {
        Task selected = taskTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select a task to edit.");
            return;
        }
        Optional<Task> result = showTaskDialog(selected);
        result.ifPresent(task -> {
            taskService.updateTask(task);
            reminderService.clearNotification(task.getId());
            reminderService.updateTasks(taskService.getAllTasks());
        });
    }

    @FXML
    private void handleMarkCompleted() {
        Task selected = taskTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select a task to mark as completed.");
            return;
        }
        if (selected.getStatus() == Status.COMPLETED) {
            showAlert(Alert.AlertType.INFORMATION, "Already Completed", "This task is already completed.");
            return;
        }
        taskService.markCompleted(selected.getId());
        reminderService.updateTasks(taskService.getAllTasks());
    }

    @FXML
    private void handleDeleteTask() {
        Task selected = taskTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select a task to delete.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Delete");
        confirm.setHeaderText("Delete Task");
        confirm.setContentText("Are you sure you want to delete \"" + selected.getTitle() + "\"?");
        styleDialog(confirm);

        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.OK) {
                taskService.deleteTask(selected.getId());
                reminderService.updateTasks(taskService.getAllTasks());
            }
        });
    }

    @FXML
    private void handleApplyFilter() {
        String prioStr = filterPriorityCombo.getValue();
        String statusStr = filterStatusCombo.getValue();
        String catStr = filterCategoryCombo.getValue();
        LocalDate deadline = filterDeadlinePicker.getValue();

        Priority priority = (prioStr != null && !"All".equals(prioStr)) ? Priority.valueOf(prioStr) : null;
        Status status = (statusStr != null && !"All".equals(statusStr)) ? Status.valueOf(statusStr) : null;
        Category category = (catStr != null && !"All".equals(catStr)) ? Category.valueOf(catStr) : null;

        List<Task> filtered = taskService.filterTasks(priority, status, deadline, category);
        taskTable.setItems(FXCollections.observableArrayList(filtered));
        updateTaskCount();
    }

    @FXML
    private void handleClearFilter() {
        filterPriorityCombo.setValue(null);
        filterStatusCombo.setValue(null);
        filterCategoryCombo.setValue(null);
        filterDeadlinePicker.setValue(null);
        taskTable.setItems(taskService.getObservableTasks());
        updateTaskCount();
    }

    // ─── Task Dialog ────────────────────────────────────────────────

    private Optional<Task> showTaskDialog(Task existing) {
        Dialog<Task> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Add New Task" : "Edit Task");
        dialog.setHeaderText(existing == null ? "Create a new task" : "Edit task details");

        ButtonType saveButtonType = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        // ─── Use VBox-based layout to avoid field overlapping ────
        VBox form = new VBox(16);
        form.setPadding(new Insets(20));
        form.setStyle("-fx-background-color: #1e1c3c;");
        form.setPrefWidth(500);

        // Title
        Label titleLabel = new Label("Title *");
        titleLabel.getStyleClass().add("form-label");
        TextField titleField = new TextField();
        titleField.setPromptText("Task title");
        titleField.getStyleClass().add("form-field");

        // Description
        Label descLabel = new Label("Description");
        descLabel.getStyleClass().add("form-label");
        TextArea descField = new TextArea();
        descField.setPromptText("Task description");
        descField.setPrefRowCount(3);
        descField.setPrefHeight(80);
        descField.getStyleClass().add("form-textarea");

        // Priority + Category row
        Label prioLabel = new Label("Priority");
        prioLabel.getStyleClass().add("form-label");
        ComboBox<Priority> priorityCombo = new ComboBox<>(
                FXCollections.observableArrayList(Priority.values()));
        priorityCombo.setValue(Priority.MEDIUM);
        priorityCombo.setPrefWidth(180);
        priorityCombo.getStyleClass().add("form-field");

        Label catLabel = new Label("Category");
        catLabel.getStyleClass().add("form-label");
        ComboBox<Category> categoryCombo = new ComboBox<>(
                FXCollections.observableArrayList(Category.values()));
        categoryCombo.setValue(Category.OTHER);
        categoryCombo.setPrefWidth(180);
        categoryCombo.getStyleClass().add("form-field");

        VBox prioBox = new VBox(4, prioLabel, priorityCombo);
        javafx.scene.layout.HBox.setHgrow(prioBox, javafx.scene.layout.Priority.ALWAYS);
        VBox catBox = new VBox(4, catLabel, categoryCombo);
        javafx.scene.layout.HBox.setHgrow(catBox, javafx.scene.layout.Priority.ALWAYS);
        javafx.scene.layout.HBox prioCatRow = new javafx.scene.layout.HBox(16, prioBox, catBox);

        // Deadline + Time row
        Label dlLabel = new Label("Deadline");
        dlLabel.getStyleClass().add("form-label");
        DatePicker deadlinePicker = new DatePicker();
        deadlinePicker.setPrefWidth(180);
        deadlinePicker.getStyleClass().add("form-field");

        Label timeLabel = new Label("Time (HH : MM)");
        timeLabel.getStyleClass().add("form-label");
        Spinner<Integer> hourSpinner = new Spinner<>(0, 23, 12);
        hourSpinner.setEditable(true);
        hourSpinner.setPrefWidth(75);
        Label colonLabel = new Label(":");
        colonLabel.setStyle("-fx-text-fill: #adb5bd; -fx-font-size: 16px; -fx-padding: 4 2 0 2;");
        Spinner<Integer> minuteSpinner = new Spinner<>(0, 59, 0);
        minuteSpinner.setEditable(true);
        minuteSpinner.setPrefWidth(75);
        javafx.scene.layout.HBox timeSpinners = new javafx.scene.layout.HBox(2, hourSpinner, colonLabel, minuteSpinner);

        VBox dateBox = new VBox(4, dlLabel, deadlinePicker);
        javafx.scene.layout.HBox.setHgrow(dateBox, javafx.scene.layout.Priority.ALWAYS);
        VBox timeBox = new VBox(4, timeLabel, timeSpinners);
        javafx.scene.layout.HBox.setHgrow(timeBox, javafx.scene.layout.Priority.ALWAYS);
        javafx.scene.layout.HBox dateTimeRow = new javafx.scene.layout.HBox(16, dateBox, timeBox);

        // Pre-fill if editing
        if (existing != null) {
            titleField.setText(existing.getTitle());
            descField.setText(existing.getDescription());
            priorityCombo.setValue(existing.getPriority());
            categoryCombo.setValue(existing.getCategory() != null ? existing.getCategory() : Category.OTHER);
            if (existing.getDeadline() != null) {
                deadlinePicker.setValue(existing.getDeadline().toLocalDate());
                hourSpinner.getValueFactory().setValue(existing.getDeadline().getHour());
                minuteSpinner.getValueFactory().setValue(existing.getDeadline().getMinute());
            }
        }

        // Assemble form
        form.getChildren().addAll(
                titleLabel, titleField,
                descLabel, descField,
                prioCatRow,
                dateTimeRow
        );

        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().setPrefWidth(540);
        styleDialog(dialog);

        // Disable Save if title is empty
        dialog.getDialogPane().lookupButton(saveButtonType).setDisable(true);
        titleField.textProperty().addListener((obs, oldVal, newVal) ->
                dialog.getDialogPane().lookupButton(saveButtonType).setDisable(
                        newVal == null || newVal.trim().isEmpty()));

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == saveButtonType) {
                Task task = existing != null ? existing : new Task();
                task.setTitle(titleField.getText().trim());
                task.setDescription(descField.getText() != null ? descField.getText().trim() : "");
                task.setPriority(priorityCombo.getValue());
                task.setCategory(categoryCombo.getValue());

                if (deadlinePicker.getValue() != null) {
                    LocalTime time = LocalTime.of(hourSpinner.getValue(), minuteSpinner.getValue());
                    task.setDeadline(LocalDateTime.of(deadlinePicker.getValue(), time));
                }
                return task;
            }
            return null;
        });

        return dialog.showAndWait();
    }

    // ─── Helpers ────────────────────────────────────────────────────

    private void updateTaskCount() {
        int count = taskTable.getItems().size();
        taskCountLabel.setText(count + (count == 1 ? " task" : " tasks"));
    }

    private void showReminderAlert(List<Task> tasks) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("⏰ Deadline Reminder");
        alert.setHeaderText("The following task(s) are due within 1 hour:");

        VBox content = new VBox(8);
        content.setPadding(new Insets(8));
        for (Task t : tasks) {
            Label lbl = new Label("⚠  " + t.getTitle() + "  —  due " +
                    (t.getDeadline() != null ? t.getDeadline().format(DT_FORMAT) : "N/A"));
            lbl.setStyle("-fx-text-fill: #feca57; -fx-font-size: 13px;");
            content.getChildren().add(lbl);
        }
        alert.getDialogPane().setContent(content);
        styleDialog(alert);
        alert.show();
    }

    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        styleDialog(alert);
        alert.showAndWait();
    }

    private void styleDialog(Dialog<?> dialog) {
        try {
            dialog.getDialogPane().getStylesheets().add(
                    getClass().getResource("/com/smarttask/view/styles.css").toExternalForm());
        } catch (Exception e) { /* ignore */ }
    }

    public void shutdown() {
        if (reminderService != null) {
            reminderService.stop();
        }
    }
}
