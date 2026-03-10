module com.smarttask {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.graphics;
    requires com.google.gson;

    opens com.smarttask to javafx.fxml;
    opens com.smarttask.controller to javafx.fxml;
    opens com.smarttask.model to com.google.gson;

    exports com.smarttask;
    exports com.smarttask.model;
    exports com.smarttask.controller;
    exports com.smarttask.service;
    exports com.smarttask.repository;
    exports com.smarttask.util;
}
