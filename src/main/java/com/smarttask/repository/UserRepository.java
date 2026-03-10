package com.smarttask.repository;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.smarttask.model.User;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Repository for persisting User credentials to a local JSON file.
 */
public class UserRepository {

    private static final String DATA_FILE = "users.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path dataPath;
    private List<User> users;

    public UserRepository() {
        this.dataPath = Paths.get(System.getProperty("user.dir"), DATA_FILE);
        this.users = new ArrayList<>();
        load();
    }

    /**
     * Authenticates a user by username and password.
     */
    public Optional<User> authenticate(String username, String password) {
        return users.stream()
                .filter(u -> u.getUsername().equalsIgnoreCase(username)
                        && u.getPassword().equals(password))
                .findFirst();
    }

    /**
     * Registers a new user. Returns false if username already exists.
     */
    public boolean register(User user) {
        boolean exists = users.stream()
                .anyMatch(u -> u.getUsername().equalsIgnoreCase(user.getUsername()));
        if (exists) {
            return false;
        }
        users.add(user);
        persist();
        return true;
    }

    private void load() {
        try {
            if (Files.exists(dataPath)) {
                String json = Files.readString(dataPath);
                Type listType = new TypeToken<List<User>>() {}.getType();
                users = GSON.fromJson(json, listType);
                if (users == null) users = new ArrayList<>();
            }
        } catch (IOException e) {
            System.err.println("[UserRepository] Failed to load users: " + e.getMessage());
            users = new ArrayList<>();
        }
    }

    private void persist() {
        try {
            Files.createDirectories(dataPath.getParent());
            Files.writeString(dataPath, GSON.toJson(users));
        } catch (IOException e) {
            System.err.println("[UserRepository] Failed to save users: " + e.getMessage());
        }
    }
}
