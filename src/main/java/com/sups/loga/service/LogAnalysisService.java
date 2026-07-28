package com.sups.loga.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@Slf4j
public class LogAnalysisService {

    private static final int MAX_LOG_SIZE = 50000; // Maximum characters to send to AI

    public String readLogFile(String logFilePath) throws IOException {
        File logFile = new File(logFilePath);

        if (!logFile.exists()) {
            throw new IOException("Log file not found: " + logFilePath);
        }

        if (!logFile.canRead()) {
            throw new IOException("Cannot read log file: " + logFilePath);
        }

        String content = FileUtils.readFileToString(logFile, StandardCharsets.UTF_8);

        // If log file is too large, get the most recent entries
        if (content.length() > MAX_LOG_SIZE) {
            content = content.substring(content.length() - MAX_LOG_SIZE);
            // Try to start from a complete log line
            int firstNewline = content.indexOf('\n');
            if (firstNewline > 0) {
                content = content.substring(firstNewline + 1);
            }
        }

        return content;
    }

    public String extractErrorsFromLog(String logContent) {
        List<String> errorLines = new ArrayList<>();
        String[] lines = logContent.split("\n");

        Pattern errorPattern = Pattern.compile(
                ".*(ERROR|SEVERE|FATAL|Exception|Error:|Failed|Caused by).*",
                Pattern.CASE_INSENSITIVE
        );

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            Matcher matcher = errorPattern.matcher(line);

            if (matcher.matches()) {
                // Include context: 2 lines before and 5 lines after
                int start = Math.max(0, i - 2);
                int end = Math.min(lines.length, i + 6);

                for (int j = start; j < end; j++) {
                    if (!errorLines.contains(lines[j])) {
                        errorLines.add(lines[j]);
                    }
                }
            }
        }

        if (errorLines.isEmpty()) {
            return logContent; // Return full log if no specific errors found
        }

        return String.join("\n", errorLines);
    }

    public List<String> findLogFiles(String directoryPath) throws IOException {
        Path rootPath = Paths.get(directoryPath);

        if (!Files.exists(rootPath)) {
            throw new IOException("Directory not found: " + directoryPath);
        }

        try (Stream<Path> paths = Files.walk(rootPath)) {
            return paths
                    .filter(Files::isRegularFile)
                    .filter(path -> {
                        String fileName = path.getFileName().toString().toLowerCase();
                        return fileName.endsWith(".log") ||
                               fileName.endsWith(".txt") ||
                               fileName.contains("log");
                    })
                    .map(Path::toString)
                    .collect(Collectors.toList());
        }
    }

    public String analyzeLogPattern(String logContent, String pattern) {
        Pattern compiledPattern = Pattern.compile(pattern, Pattern.CASE_INSENSITIVE);
        String[] lines = logContent.split("\n");
        List<String> matchingLines = new ArrayList<>();

        for (String line : lines) {
            Matcher matcher = compiledPattern.matcher(line);
            if (matcher.find()) {
                matchingLines.add(line);
            }
        }

        return String.join("\n", matchingLines);
    }
}
