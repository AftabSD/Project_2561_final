/*
 * Copyright (C) 2025 Shivaji Patil, College of the North Atlantic
 * All rights reserved.
 * 
 * Aircraft Simulation Project
 */

import java.io.FileWriter;
import java.io.FileReader;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Utility class to handle flight data in JSON format
 */
public class FlightDataJSON {
    private static final String JSON_FILE_PATH = "flight_data.json";
    private static final StringBuilder jsonBuilder = new StringBuilder();
    
    /**
     * Write flight data to JSON file
     */
    public static void writeFlightData(double roll, double pitch, double yaw,
                                 double rollTarget, double pitchTarget, double yawTarget,
                                 double speed, double distance, String flightStatus, double altitude) {
        try (FileWriter writer = new FileWriter(JSON_FILE_PATH)) {
            // Build JSON manually - simpler than adding external libraries
            jsonBuilder.setLength(0); // Clear builder
            jsonBuilder.append("{\n");
            jsonBuilder.append("  \"roll\": ").append(roll).append(",\n");
            jsonBuilder.append("  \"pitch\": ").append(pitch).append(",\n");
            jsonBuilder.append("  \"yaw\": ").append(yaw).append(",\n");
            jsonBuilder.append("  \"rollTarget\": ").append(rollTarget).append(",\n");
            jsonBuilder.append("  \"pitchTarget\": ").append(pitchTarget).append(",\n");
            jsonBuilder.append("  \"yawTarget\": ").append(yawTarget).append(",\n");
            jsonBuilder.append("  \"speed\": ").append(speed).append(",\n");
            jsonBuilder.append("  \"distance\": ").append(distance).append(",\n");
            jsonBuilder.append("  \"flightStatus\": \"").append(escapeJsonString(flightStatus)).append("\",\n");
            jsonBuilder.append("  \"altitude\": ").append(altitude).append("\n");
            jsonBuilder.append("}");
            
            writer.write(jsonBuilder.toString());
            writer.flush();
        } catch (IOException e) {
            System.err.println("Error writing to JSON file: " + e.getMessage());
        }
    }
    
    /**
     * Read flight data from JSON file
     */
    public static Map<String, Object> readFlightData() {
        Map<String, Object> data = new HashMap<>();
        
        try (FileReader reader = new FileReader(JSON_FILE_PATH)) {
            // Simple JSON parser for our specific format
            StringBuilder content = new StringBuilder();
            int c;
            while ((c = reader.read()) != -1) {
                content.append((char) c);
            }
            
            String jsonContent = content.toString();
            
            // Extract values using string manipulation (simple parser)
            data.put("roll", extractDoubleValue(jsonContent, "roll"));
            data.put("pitch", extractDoubleValue(jsonContent, "pitch"));
            data.put("yaw", extractDoubleValue(jsonContent, "yaw"));
            data.put("rollTarget", extractDoubleValue(jsonContent, "rollTarget"));
            data.put("pitchTarget", extractDoubleValue(jsonContent, "pitchTarget"));
            data.put("yawTarget", extractDoubleValue(jsonContent, "yawTarget"));
            data.put("speed", extractDoubleValue(jsonContent, "speed"));
            data.put("distance", extractDoubleValue(jsonContent, "distance"));
            data.put("flightStatus", extractStringValue(jsonContent, "flightStatus"));
            data.put("altitude", extractDoubleValue(jsonContent, "altitude"));
            
        } catch (IOException e) {
            System.err.println("Error reading JSON file: " + e.getMessage());
            // Set default values if file can't be read
            data.put("roll", 0.0);
            data.put("pitch", 0.0);
            data.put("yaw", 0.0);
            data.put("rollTarget", 0.0);
            data.put("pitchTarget", 0.0);
            data.put("yawTarget", 0.0);
            data.put("speed", 250.0); // Start with a reasonable speed
            data.put("distance", 0.5); // Start with a non-zero distance
            data.put("flightStatus", "Wings Level | Level | Straight"); // Use a valid flight status
            data.put("altitude", 11000.0);
        }
        
        return data;
    }
    
    /**
     * Extract double value from JSON string
     */
    private static double extractDoubleValue(String json, String key) {
        int keyIndex = json.indexOf("\"" + key + "\":");
        if (keyIndex == -1) return 0.0;
        
        int valueStartIndex = keyIndex + key.length() + 3; // Skip "key":
        int valueEndIndex = json.indexOf(",", valueStartIndex);
        if (valueEndIndex == -1) {
            valueEndIndex = json.indexOf("\n", valueStartIndex);
        }
        
        if (valueEndIndex == -1) return 0.0;
        
        String valueStr = json.substring(valueStartIndex, valueEndIndex).trim();
        try {
            return Double.parseDouble(valueStr);
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }
    
    /**
     * Extract string value from JSON string
     */
    private static String extractStringValue(String json, String key) {
        int keyIndex = json.indexOf("\"" + key + "\":");
        if (keyIndex == -1) return "";
        
        int valueStartIndex = json.indexOf("\"", keyIndex + key.length() + 3) + 1; // Skip "key": "
        int valueEndIndex = json.indexOf("\"", valueStartIndex);
        
        if (valueStartIndex == -1 || valueEndIndex == -1) return "";
        
        return json.substring(valueStartIndex, valueEndIndex);
    }
    
    /**
     * Escape special characters in JSON string
     */
    private static String escapeJsonString(String input) {
        if (input == null) return "";
        
        StringBuilder escaped = new StringBuilder();
        for (char c : input.toCharArray()) {
            switch (c) {
                case '\"': escaped.append("\\\""); break;
                case '\\': escaped.append("\\\\"); break;
                case '/': escaped.append("\\/"); break;
                case '\b': escaped.append("\\b"); break;
                case '\f': escaped.append("\\f"); break;
                case '\n': escaped.append("\\n"); break;
                case '\r': escaped.append("\\r"); break;
                case '\t': escaped.append("\\t"); break;
                default: escaped.append(c);
            }
        }
        
        return escaped.toString();
    }
    
    /**
     * Create a thread that reads flight data from JSON and displays it
     */
    public static Thread createJSONDisplayThread(AtomicBoolean running) {
        return new Thread(() -> {
            try {
                while (running.get()) {
                    // Read data from JSON file
                    Map<String, Object> data = readFlightData();
                    
                        // Use ANSI code to move cursor to a specific position instead of clearing screen
                    System.out.print("\033[10;1H"); // Move to row 10, column 1
                    // Print some blank lines to overwrite previous output instead of clearing
                    System.out.println("                                                                      ");
                    System.out.println("                                                                      ");
                    System.out.println("                                                                      ");
                    System.out.println("                                                                      ");
                    System.out.println("                                                                      ");
                    System.out.println("                                                                      ");
                    System.out.println("                                                                      ");
                    System.out.println("                                                                      ");
                    System.out.println("                                                                      ");
                    System.out.println("                                                                      ");
                    // Return to position
                    System.out.print("\033[10;1H"); // Move back to row 10, column 1
                    
                    // Display header with simple format
                    System.out.println("AIRCRAFT PARAMETERS (FROM JSON FILE):\n");
                    
                    // Display orientation parameters
                    System.out.println("ORIENTATION:");
                    
                    // Format roll, pitch, yaw values with color indicators
                    double rollValue = (Double) data.get("roll");
                    double pitchValue = (Double) data.get("pitch");
                    double yawValue = (Double) data.get("yaw");
                    
                    String rollColor = Math.abs(rollValue) < 5 ? "\033[32m" : "\033[33m"; // Green if level, yellow otherwise
                    String pitchColor = Math.abs(pitchValue) < 5 ? "\033[32m" : "\033[33m";
                    String yawColor = Math.abs(yawValue) < 5 ? "\033[32m" : "\033[33m";
                    
                    System.out.printf("ROLL:   %s%+6.1f°\033[0m (target: %+.1f°)\n",
                               rollColor, rollValue, (Double) data.get("rollTarget"));
                    System.out.printf("PITCH:  %s%+6.1f°\033[0m (target: %+.1f°)\n",
                               pitchColor, pitchValue, (Double) data.get("pitchTarget"));
                    System.out.printf("YAW:    %s%+6.1f°\033[0m (target: %+.1f°)\n\n",
                               yawColor, yawValue, (Double) data.get("yawTarget"));
                    
                    // Display flight data parameters
                    System.out.println("FLIGHT DATA:");
                    System.out.printf("Speed    : %.1f km/h\n", (Double) data.get("speed"));
                    System.out.printf("DISTANCE TRAVELLED: %.1f km\n\n", (Double) data.get("distance"));
                    
                    // Display flight status
                    System.out.printf("Flight Status: %s\n\n", data.get("flightStatus"));
                    
                    // Display mode and quit info
                    System.out.println("AUTONOMOUS MODE ACTIVE");
                    System.out.println("Press 'q' to quit simulator");
                    
                    // Sleep to control update rate
                    Thread.sleep(200); // Update at 5 Hz
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.out.println("JSON display thread interrupted.");
            }
        });
    }
}
