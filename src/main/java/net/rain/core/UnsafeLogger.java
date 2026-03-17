package net.rain.core;

import net.minecraftforge.fml.loading.FMLPaths;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class UnsafeLogger {
    private static final String LOG_FILE = "logs/nounsafe.log";
    private static final DateTimeFormatter TIME_FORMATTER = 
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    private static PrintWriter logWriter;
    private static boolean initialized = false;
    
    public static synchronized void init() {
        if (initialized) return;
        
        try {
            Path gameDir = FMLPaths.GAMEDIR.get();
            Path logPath = gameDir.resolve(LOG_FILE);
            
            Files.createDirectories(logPath.getParent());
            
            if (Files.exists(logPath)) {
                try {
                    Files.delete(logPath);
                } catch (IOException e) {
                    System.err.println("[UnsafeLogger] Failed to delete old log: " + e.getMessage());
                }
            }
            
            logWriter = new PrintWriter(new BufferedWriter(
                new FileWriter(logPath.toFile(), false)), true);
            
            initialized = true;
            log("=== Unsafe Detector Started at " + LocalDateTime.now() + " ===");
            log("Log file: " + logPath.toAbsolutePath());
            
        } catch (IOException e) {
            System.err.println("[UnsafeLogger] Failed to initialize logger: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    public static synchronized void log(String message) {
        if (!initialized) init();
        if (logWriter != null) {
            String timestamp = LocalDateTime.now().format(TIME_FORMATTER);
            logWriter.println("[" + timestamp + "] " + message);
        }
    }
    
    public static void error(String message) {
        log("[WARN] " + message);
    }
    
    public static void warn(String message) {
        log("[WARN] " + message);
    }
    
    public static void logUnsafeDetected(String className, StackTraceElement[] stackTrace) {
        error("Class using Unsafe detected: " + className);
        log("Call stack:");
        for (StackTraceElement element : stackTrace) {
            log("    at " + element.toString());
        }
        log("--- End of stack trace ---");
    }
    

    public static synchronized void shutdown() {
        if (logWriter != null) {
            log("=== Unsafe Detector Shutdown ===");
            logWriter.close();
            initialized = false;
        }
    }
}