package com.example.gpustore;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import javax.swing.JDialog;
import javax.swing.JOptionPane;
import java.awt.GraphicsEnvironment;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.Properties;

@SpringBootApplication
public class GpustoreApplication {

    public static void main(String[] args) {
        // Allow desktop Swing popups inside Spring Boot
        System.setProperty("java.awt.headless", "false");

        // Test MySQL connection BEFORE Spring Boot starts
        if (!checkDatabaseWithPopup()) {
            System.exit(1);
            return;
        }

        SpringApplication.run(GpustoreApplication.class, args);
    }

    private static boolean checkDatabaseWithPopup() {
        Properties appProps = new Properties();
        try (InputStream in = GpustoreApplication.class
                .getClassLoader()
                .getResourceAsStream("application.properties")) {
            if (in == null) {
                showPopup(
                        "Database Connection Failed",
                        "Connection failed with database!\n\napplication.properties file was not found.",
                        JOptionPane.ERROR_MESSAGE
                );
                return false;
            }
            appProps.load(in);
        } catch (Exception e) {
            showPopup(
                    "Database Connection Failed",
                    "Connection failed with database!\n\nCould not read application.properties:\n" + e.getMessage(),
                    JOptionPane.ERROR_MESSAGE
            );
            return false;
        }

        String url = appProps.getProperty("spring.datasource.url", "").trim();
        String username = appProps.getProperty("spring.datasource.username", "").trim();
        String password = appProps.getProperty("spring.datasource.password", "");

        if (url.isEmpty()) {
            showPopup(
                    "Database Connection Failed",
                    "Connection failed with database!\n\nspring.datasource.url is missing in application.properties.",
                    JOptionPane.ERROR_MESSAGE
            );
            return false;
        }

        Properties connProps = new Properties();
        connProps.setProperty("user", username);
        connProps.setProperty("password", password);
        connProps.setProperty("connectTimeout", "5000");

        try (Connection connection = DriverManager.getConnection(url, connProps)) {
            if (connection.isValid(3)) {
                String dbName = connection.getCatalog();
                String message = (dbName != null && !dbName.isBlank())
                        ? "Connected with database successfully!\n\nDatabase: " + dbName
                        : "Connected with database successfully!";
                System.out.println("[DB CHECK] " + message.replace("\n\n", " | "));
                showPopup("Database Connected", message, JOptionPane.INFORMATION_MESSAGE);
                return true;
            }

            showPopup(
                    "Database Connection Failed",
                    "Connection failed with database!\n\nDatabase did not respond to the validation check.",
                    JOptionPane.ERROR_MESSAGE
            );
            return false;
        } catch (Exception e) {
            String message = "Connection failed with database!\n\nReason: " + e.getMessage()
                    + "\n\nPlease make sure MySQL is running and your application.properties settings are correct.";
            System.err.println("[DB CHECK] " + message.replace("\n\n", " | "));
            showPopup("Database Connection Failed", message, JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    private static void showPopup(String title, String message, int messageType) {
        if (GraphicsEnvironment.isHeadless()) {
            return;
        }
        JOptionPane pane = new JOptionPane(message, messageType);
        JDialog dialog = pane.createDialog(title);
        dialog.setAlwaysOnTop(true);
        dialog.setLocationRelativeTo(null);
        dialog.setVisible(true);
        dialog.dispose();
    }
}