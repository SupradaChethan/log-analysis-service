package com.sups.loga.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@Slf4j
public class CodeAnalysisService {

    private static final int MAX_CODE_SIZE = 30000; // Maximum characters for code context

    public String analyzeCodebase(String codebasePath, String errorContext) throws IOException {
        Path rootPath = Paths.get(codebasePath);

        if (!Files.exists(rootPath)) {
            throw new IOException("Codebase path not found: " + codebasePath);
        }

        // Extract relevant class/method names from error context
        List<String> relevantFiles = findRelevantFiles(rootPath, errorContext);

        StringBuilder codeContext = new StringBuilder();
        codeContext.append("=== CODEBASE ANALYSIS ===\n\n");

        // Read relevant files
        for (String filePath : relevantFiles) {
            try {
                String content = Files.readString(Paths.get(filePath));
                codeContext.append("File: ").append(filePath).append("\n");
                codeContext.append("---\n");
                codeContext.append(content);
                codeContext.append("\n\n");

                // Limit total size
                if (codeContext.length() > MAX_CODE_SIZE) {
                    break;
                }
            } catch (IOException e) {
                log.warn("Could not read file: {}", filePath);
            }
        }

        // If no relevant files found or context is small, include project structure
        if (codeContext.length() < 1000) {
            codeContext.append(getProjectStructure(rootPath));
        }

        return codeContext.toString();
    }

    private List<String> findRelevantFiles(Path rootPath, String errorContext) throws IOException {
        List<String> relevantFiles = new ArrayList<>();

        // Extract class names from error context (e.g., from stack traces)
        List<String> classNames = extractClassNames(errorContext);

        try (Stream<Path> paths = Files.walk(rootPath)) {
            List<Path> javaFiles = paths
                    .filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".java"))
                    .collect(Collectors.toList());

            // First, find files that match extracted class names
            for (String className : classNames) {
                for (Path javaFile : javaFiles) {
                    if (javaFile.getFileName().toString().equals(className + ".java")) {
                        relevantFiles.add(javaFile.toString());
                    }
                }
            }

            // If no matches, include main application files and controllers
            if (relevantFiles.isEmpty()) {
                for (Path javaFile : javaFiles) {
                    String pathStr = javaFile.toString();
                    if (pathStr.contains("Application.java") ||
                        pathStr.contains("Controller.java") ||
                        pathStr.contains("Service.java") ||
                        pathStr.contains("Config")) {
                        relevantFiles.add(pathStr);
                        if (relevantFiles.size() >= 5) break;
                    }
                }
            }
        }

        return relevantFiles;
    }

    private List<String> extractClassNames(String errorContext) {
        List<String> classNames = new ArrayList<>();

        // Pattern to match Java class names in stack traces: at package.ClassName.method
        String[] lines = errorContext.split("\n");
        for (String line : lines) {
            if (line.contains("at ") && line.contains(".")) {
                try {
                    String stackLine = line.trim();
                    if (stackLine.startsWith("at ")) {
                        stackLine = stackLine.substring(3);
                        int methodStart = stackLine.lastIndexOf('.');
                        if (methodStart > 0) {
                            String classPath = stackLine.substring(0, methodStart);
                            int classStart = classPath.lastIndexOf('.');
                            if (classStart > 0) {
                                String className = classPath.substring(classStart + 1);
                                // Remove inner class notation
                                if (className.contains("$")) {
                                    className = className.substring(0, className.indexOf("$"));
                                }
                                if (!classNames.contains(className)) {
                                    classNames.add(className);
                                }
                            }
                        }
                    }
                } catch (Exception e) {
                    // Skip malformed lines
                }
            }
        }

        return classNames;
    }

    private String getProjectStructure(Path rootPath) throws IOException {
        StringBuilder structure = new StringBuilder();
        structure.append("=== PROJECT STRUCTURE ===\n\n");

        // Read pom.xml if exists
        Path pomPath = rootPath.resolve("pom.xml");
        if (Files.exists(pomPath)) {
            structure.append("Maven Configuration (pom.xml):\n");
            String pomContent = Files.readString(pomPath);
            structure.append(pomContent.substring(0, Math.min(pomContent.length(), 5000)));
            structure.append("\n\n");
        }

        // Read application.properties or application.yml
        Path propsPath = rootPath.resolve("src/main/resources/application.properties");
        Path ymlPath = rootPath.resolve("src/main/resources/application.yml");

        if (Files.exists(propsPath)) {
            structure.append("Application Configuration:\n");
            structure.append(Files.readString(propsPath));
            structure.append("\n\n");
        } else if (Files.exists(ymlPath)) {
            structure.append("Application Configuration:\n");
            structure.append(Files.readString(ymlPath));
            structure.append("\n\n");
        }

        return structure.toString();
    }

    public String findConfigurationIssues(String codebasePath) throws IOException {
        Path rootPath = Paths.get(codebasePath);
        StringBuilder issues = new StringBuilder();

        // Check for common configuration files
        Path pomPath = rootPath.resolve("pom.xml");
        Path applicationProps = rootPath.resolve("src/main/resources/application.properties");
        Path applicationYml = rootPath.resolve("src/main/resources/application.yml");

        if (!Files.exists(pomPath)) {
            issues.append("- Maven pom.xml not found\n");
        }

        if (!Files.exists(applicationProps) && !Files.exists(applicationYml)) {
            issues.append("- No application configuration file found (application.properties or application.yml)\n");
        }

        return issues.length() > 0 ? issues.toString() : "No obvious configuration issues found";
    }
}
