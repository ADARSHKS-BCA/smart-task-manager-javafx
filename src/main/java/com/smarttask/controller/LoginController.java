package com.smarttask.controller;

import com.smarttask.model.User;
import com.smarttask.repository.UserRepository;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.Optional;

/**
 * Controller for the Login / Sign Up view.
 * Handles authentication and navigates to the main dashboard on success.
 */
public class LoginController {

    @FXML private Button loginTabBtn;
    @FXML private Button signupTabBtn;

    @FXML private VBox loginPane;
    @FXML private VBox signupPane;

    @FXML private TextField loginUsername;
    @FXML private PasswordField loginPassword;

    @FXML private TextField signupFullName;
    @FXML private TextField signupUsername;
    @FXML private PasswordField signupPassword;
    @FXML private PasswordField signupConfirm;

    @FXML private Label statusLabel;

    private final UserRepository userRepository = new UserRepository();

    // ─── Tab Toggle ─────────────────────────────────────────────────

    @FXML
    private void handleLoginTab() {
        loginPane.setVisible(true);
        loginPane.setManaged(true);
        signupPane.setVisible(false);
        signupPane.setManaged(false);
        loginTabBtn.getStyleClass().add("auth-tab-active");
        signupTabBtn.getStyleClass().remove("auth-tab-active");
        statusLabel.setText("");
    }

    @FXML
    private void handleSignupTab() {
        loginPane.setVisible(false);
        loginPane.setManaged(false);
        signupPane.setVisible(true);
        signupPane.setManaged(true);
        signupTabBtn.getStyleClass().add("auth-tab-active");
        loginTabBtn.getStyleClass().remove("auth-tab-active");
        statusLabel.setText("");
    }

    // ─── Login ──────────────────────────────────────────────────────

    @FXML
    private void handleLogin() {
        String username = loginUsername.getText().trim();
        String password = loginPassword.getText();

        if (username.isEmpty() || password.isEmpty()) {
            showStatus("Please enter both username and password.", true);
            return;
        }

        Optional<User> user = userRepository.authenticate(username, password);
        if (user.isPresent()) {
            showStatus("Welcome back, " + user.get().getFullName() + "!", false);
            navigateToDashboard(user.get().getFullName());
        } else {
            showStatus("Invalid username or password.", true);
        }
    }

    // ─── Sign Up ────────────────────────────────────────────────────

    @FXML
    private void handleSignup() {
        String fullName = signupFullName.getText().trim();
        String username = signupUsername.getText().trim();
        String password = signupPassword.getText();
        String confirm = signupConfirm.getText();

        if (fullName.isEmpty() || username.isEmpty() || password.isEmpty()) {
            showStatus("Please fill in all fields.", true);
            return;
        }

        if (username.length() < 3) {
            showStatus("Username must be at least 3 characters.", true);
            return;
        }

        if (password.length() < 4) {
            showStatus("Password must be at least 4 characters.", true);
            return;
        }

        if (!password.equals(confirm)) {
            showStatus("Passwords do not match.", true);
            return;
        }

        User newUser = new User(username, password, fullName);
        boolean success = userRepository.register(newUser);

        if (success) {
            showStatus("Account created! Switching to login…", false);
            // Auto-switch to login tab after brief delay
            javafx.animation.PauseTransition pause = new javafx.animation.PauseTransition(javafx.util.Duration.seconds(1.2));
            pause.setOnFinished(e -> handleLoginTab());
            pause.play();
        } else {
            showStatus("Username already exists. Try a different one.", true);
        }
    }

    // ─── Navigation ─────────────────────────────────────────────────

    private void navigateToDashboard(String displayName) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/smarttask/view/MainView.fxml"));
            Parent root = loader.load();

            Scene scene = new Scene(root, 960, 640);
            scene.getStylesheets().add(
                    getClass().getResource("/com/smarttask/view/styles.css").toExternalForm());

            Stage stage = (Stage) loginUsername.getScene().getWindow();
            stage.setTitle("Smart Task Manager  —  " + displayName);
            stage.setScene(scene);

            // Graceful shutdown hook
            TaskController controller = loader.getController();
            stage.setOnCloseRequest(event -> controller.shutdown());

        } catch (Exception e) {
            showStatus("Error loading dashboard: " + e.getMessage(), true);
            e.printStackTrace();
        }
    }

    // ─── Helpers ────────────────────────────────────────────────────

    private void showStatus(String message, boolean isError) {
        statusLabel.setText(message);
        statusLabel.getStyleClass().removeAll("auth-status-error", "auth-status-success");
        statusLabel.getStyleClass().add(isError ? "auth-status-error" : "auth-status-success");
    }
}
