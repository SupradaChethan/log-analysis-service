package com.sups.loga.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LogAnalysisServiceTest {

    private LogAnalysisService logAnalysisService;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        logAnalysisService = new LogAnalysisService();
    }

    @Test
    void testExtractErrorsFromLog() {
        String logContent = """
                2025-01-01 10:00:00 INFO  Application started
                2025-01-01 10:00:01 DEBUG Loading configuration
                2025-01-01 10:00:02 ERROR Failed to connect to database
                java.sql.SQLException: Connection refused
                    at com.example.Database.connect(Database.java:45)
                2025-01-01 10:00:03 INFO  Retrying connection
                2025-01-01 10:00:04 ERROR Authentication failed
                """;

        String errors = logAnalysisService.extractErrorsFromLog(logContent);

        assertTrue(errors.contains("ERROR"));
        assertTrue(errors.contains("Failed to connect to database"));
        assertTrue(errors.contains("SQLException"));
        assertTrue(errors.contains("Authentication failed"));
    }

    @Test
    void testExtractErrorsFromLogWithNoErrors() {
        String logContent = """
                2025-01-01 10:00:00 INFO  Application started
                2025-01-01 10:00:01 DEBUG Loading configuration
                2025-01-01 10:00:02 INFO  Configuration loaded successfully
                """;

        String result = logAnalysisService.extractErrorsFromLog(logContent);

        // Should return original content when no errors found
        assertEquals(logContent, result);
    }

    @Test
    void testReadLogFile() throws IOException {
        // Create a temporary log file
        Path logFile = tempDir.resolve("test.log");
        String content = "Test log content\nLine 2\nLine 3";
        Files.writeString(logFile, content);

        String result = logAnalysisService.readLogFile(logFile.toString());

        assertEquals(content, result);
    }

    @Test
    void testReadLogFileNotFound() {
        String nonExistentPath = tempDir.resolve("nonexistent.log").toString();

        assertThrows(IOException.class, () -> {
            logAnalysisService.readLogFile(nonExistentPath);
        });
    }

    @Test
    void testFindLogFiles() throws IOException {
        // Create test log files
        Files.writeString(tempDir.resolve("app.log"), "log content");
        Files.writeString(tempDir.resolve("error.log"), "error log");
        Files.writeString(tempDir.resolve("data.txt"), "not a log");
        Files.writeString(tempDir.resolve("readme.md"), "readme");

        List<String> logFiles = logAnalysisService.findLogFiles(tempDir.toString());

        // Should find .log and .txt files
        assertTrue(logFiles.size() >= 2);
        assertTrue(logFiles.stream().anyMatch(f -> f.contains("app.log")));
        assertTrue(logFiles.stream().anyMatch(f -> f.contains("error.log")));
    }

    @Test
    void testAnalyzeLogPattern() {
        String logContent = """
                2025-01-01 10:00:00 INFO  User login successful
                2025-01-01 10:00:01 ERROR Failed login attempt
                2025-01-01 10:00:02 INFO  User logout
                2025-01-01 10:00:03 ERROR Connection timeout
                """;

        String result = logAnalysisService.analyzeLogPattern(logContent, "ERROR");

        assertTrue(result.contains("Failed login attempt"));
        assertTrue(result.contains("Connection timeout"));
        assertFalse(result.contains("User login successful"));
    }
}
