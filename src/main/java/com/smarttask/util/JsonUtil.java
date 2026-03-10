package com.smarttask.util;

import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import com.smarttask.model.Task;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Utility class for JSON serialization & deserialization of Task objects.
 * Demonstrates File I/O and JSON processing with Gson.
 */
public class JsonUtil {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .registerTypeAdapter(LocalDateTime.class, (JsonSerializer<LocalDateTime>)
                    (src, typeOfSrc, context) -> new JsonPrimitive(src.format(FORMATTER)))
            .registerTypeAdapter(LocalDateTime.class, (JsonDeserializer<LocalDateTime>)
                    (json, typeOfT, context) -> LocalDateTime.parse(json.getAsString(), FORMATTER))
            .create();

    private JsonUtil() {
        // Utility class – no instantiation
    }

    /**
     * Serializes a list of tasks to JSON and writes to the given file path.
     *
     * @param tasks the list of tasks to save
     * @param path  target file path
     * @throws IOException if an I/O error occurs
     */
    public static void saveTasks(List<Task> tasks, Path path) throws IOException {
        String json = GSON.toJson(tasks);
        Files.createDirectories(path.getParent());
        Files.writeString(path, json);
    }

    /**
     * Reads JSON from the given file path and deserializes into a list of tasks.
     *
     * @param path source file path
     * @return list of tasks; empty list if file doesn't exist
     * @throws IOException if an I/O error occurs
     */
    public static List<Task> loadTasks(Path path) throws IOException {
        if (!Files.exists(path)) {
            return new ArrayList<>();
        }
        String json = Files.readString(path);
        Type listType = new TypeToken<List<Task>>() {}.getType();
        List<Task> tasks = GSON.fromJson(json, listType);
        return tasks != null ? tasks : new ArrayList<>();
    }
}
