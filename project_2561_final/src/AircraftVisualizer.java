/*
 * Copyright (C) 2025 Shivaji Patil, College of the North Atlantic
 * All rights reserved.
 * 
 * Aircraft Simulation Project
 */

import java.util.Arrays;

/**
 * Visualizes a 3D aircraft moving across the screen using ASCII art in the terminal
 * Shows all information in a single unified panel
 */
public class AircraftVisualizer {
    // ANSI color codes
    private static final String RESET = "\u001B[0m";
    private static final String RED = "\u001B[31m";
    private static final String GREEN = "\u001B[32m";
    private static final String BLUE = "\u001B[34m";
    private static final String YELLOW = "\u001B[33m";
    private static final String CYAN = "\u001B[36m";
    private static final String WHITE = "\u001B[37m";
    private static final String BOLD = "\u001B[1m";
    private static final String GRAY = "\u001B[90m";

    // Panel dimensions
    private static final int PANEL_WIDTH = 80;  
    private static final int PANEL_HEIGHT = 20; 
    
    // Display buffer
    private char[][] displayBuffer;
    private String[][] colorBuffer;
    
    // Aircraft position
    private int position = 0;
    private static final int MAX_POSITION = 70;
    private int updateCount = 0;  // Counter to control movement speed
    
    // Color mode
    private boolean colorEnabled;
    
    /**
     * Creates a new aircraft visualizer
     * @param colorEnabled Whether to use ANSI color in the visualization
     */
    public AircraftVisualizer(boolean colorEnabled) {
        this.displayBuffer = new char[PANEL_HEIGHT][PANEL_WIDTH];
        this.colorBuffer = new String[PANEL_HEIGHT][PANEL_WIDTH];
        this.colorEnabled = colorEnabled;
        clearBuffer();
    }
    
    /**
     * Clears the display buffer
     */
    private void clearBuffer() {
        for (int y = 0; y < PANEL_HEIGHT; y++) {
            Arrays.fill(displayBuffer[y], ' ');
            Arrays.fill(colorBuffer[y], "");
        }
    }
    
    /**
     * Sets a character at the specified position in the buffer with color
     */
    private void setChar(int x, int y, char c, String color) {
        if (x >= 0 && x < PANEL_WIDTH && y >= 0 && y < PANEL_HEIGHT) {
            displayBuffer[y][x] = c;
            colorBuffer[y][x] = color;
        }
    }
    
    /**
     * Draws a string at the specified position
     */
    private void drawStringAt(int x, int y, String str, String color) {
        for (int i = 0; i < str.length(); i++) {
            char c = str.charAt(i);
            if (c != ' ') {
                setChar(x + i, y, c, color);
            }
        }
    }
    
    /**
     * Draws a frame/border around the entire display
     */
    private void drawFrame() {
        String frameColor = colorEnabled ? CYAN : "";
        
        // Draw horizontal borders
        for (int x = 0; x < PANEL_WIDTH; x++) {
            setChar(x, 0, '═', frameColor);
            setChar(x, PANEL_HEIGHT - 1, '═', frameColor);
        }
        
        // Draw vertical borders
        for (int y = 0; y < PANEL_HEIGHT; y++) {
            setChar(0, y, '║', frameColor);
            setChar(PANEL_WIDTH - 1, y, '║', frameColor);
        }
        
        // Draw corners
        setChar(0, 0, '╔', frameColor);
        setChar(PANEL_WIDTH - 1, 0, '╗', frameColor);
        setChar(0, PANEL_HEIGHT - 1, '╚', frameColor);
        setChar(PANEL_WIDTH - 1, PANEL_HEIGHT - 1, '╝', frameColor);
        
        // Draw title
        String title = " AIRCRAFT FLIGHT SIMULATOR ";
        drawStringAt((PANEL_WIDTH - title.length()) / 2, 0, title, colorEnabled ? BOLD + WHITE : "");
    }
    
    // Ground reference method removed - replaced with stable display
    
    /**
     * Draws flight data on the panel
     */
    private void drawFlightData(double roll, double pitch, double yaw, 
                               double rollTarget, double pitchTarget, double yawTarget) {
        String dataColor = colorEnabled ? CYAN : "";
        String valueColor = colorEnabled ? WHITE : "";
        
        int dataY = PANEL_HEIGHT - 5;
        
        // Draw axes data with deviation
        drawStringAt(3, dataY, "ROLL: ", dataColor);
        drawStringAt(9, dataY, String.format("%+6.1f° (target: %+.1f°)", roll, rollTarget), valueColor);
        
        drawStringAt(3, dataY + 1, "PITCH:", dataColor);
        drawStringAt(9, dataY + 1, String.format("%+6.1f° (target: %+.1f°)", pitch, pitchTarget), valueColor);
        
        drawStringAt(3, dataY + 2, "YAW:  ", dataColor);
        drawStringAt(9, dataY + 2, String.format("%+6.1f° (target: %+.1f°)", yaw, yawTarget), valueColor);
        
        // Draw flight mode info on right side
        String flightMode = getFlightMode(roll, pitch, yaw);
        drawStringAt(PANEL_WIDTH - flightMode.length() - 5, dataY + 1, flightMode, 
                    colorEnabled ? YELLOW : "");
    }
    
    /**
     * Determines the current flight mode based on orientation
     */
    private String getFlightMode(double roll, double pitch, double yaw) {
        if (Math.abs(roll) > 45) {
            return "STEEP BANK";
        } else if (Math.abs(roll) > 15) {
            return roll < 0 ? "LEFT BANK" : "RIGHT BANK";
        } else if (pitch < -10) {
            return "CLIMBING";
        } else if (pitch > 10) {
            return "DESCENDING";
        } else if (Math.abs(yaw) > 10) {
            return yaw < 0 ? "TURNING LEFT" : "TURNING RIGHT";
        } else {
            return "LEVEL FLIGHT";
        }
    }
    
    /**
     * Updates the aircraft visualization based on current roll, pitch, and yaw values
     * @param roll Current roll value in degrees (-180 to 180)
     * @param pitch Current pitch value in degrees (-90 to 90)
     * @param yaw Current yaw value in degrees (-180 to 180)
     */
    public void update(double roll, double pitch, double yaw) {
        update(roll, pitch, yaw, roll, pitch, yaw);
    }
    
    /**
     * Updates the visualization with both current and target values
     * Simplified to only show numerical data without ASCII art aircraft
     */
    public void update(double roll, double pitch, double yaw,
                      double rollTarget, double pitchTarget, double yawTarget) {
        clearBuffer();
        
        // Draw elements without the rolling aircraft
        drawFrame();
        drawFlightData(roll, pitch, yaw, rollTarget, pitchTarget, yawTarget);
        drawStableDisplay(roll, pitch, yaw);
    }
    
    /**
     * Draws a stable display showing the aircraft orientation data without ASCII art
     * This replaces the rolling aircraft visualization with a simple, fixed display
     * Includes speed and distance information
     */
    private void drawStableDisplay(double roll, double pitch, double yaw) {
        int centerY = PANEL_HEIGHT / 2;
        int centerX = PANEL_WIDTH / 2 - 15;
        
        // Display title
        String titleColor = colorEnabled ? CYAN : "";
        String valueColor = colorEnabled ? GREEN : "";
        String statusColor = colorEnabled ? YELLOW : "";
        String infoColor = colorEnabled ? WHITE : "";
        
        drawStringAt(centerX, centerY - 6, "AIRCRAFT SIMULATION DATA", titleColor + BOLD);
        drawStringAt(centerX, centerY - 5, "----------------------", titleColor);
        
        // Format orientation values with 1 decimal place
        String rollStr = String.format("Roll  : %+6.1f°", roll);
        String pitchStr = String.format("Pitch : %+6.1f°", pitch);
        String yawStr = String.format("Yaw   : %+6.1f°", yaw);
        
        // Draw orientation values in a fixed position
        drawStringAt(centerX, centerY - 3, rollStr, valueColor);
        drawStringAt(centerX, centerY - 2, pitchStr, valueColor);
        drawStringAt(centerX, centerY - 1, yawStr, valueColor);
        
        // Draw speed and distance information
        double speed = calculateSpeed(roll, pitch, yaw);
        double distance = calculateDistance();
        
        String speedStr = String.format("Speed    : %.1f km/h", speed);
        String distanceStr = String.format("Distance : %.1f km", distance);
        
        drawStringAt(centerX, centerY + 1, speedStr, infoColor);
        drawStringAt(centerX, centerY + 2, distanceStr, infoColor);
        
        // Draw current flight attitude description
        String attitudeMsg = getAttitudeDescription(roll, pitch, yaw);
        drawStringAt(centerX, centerY + 4, "Flight Status: " + attitudeMsg, statusColor);
    }
    
    /**
     * Returns a text description of the current flight attitude
     */
    private String getAttitudeDescription(double roll, double pitch, double yaw) {
        StringBuilder sb = new StringBuilder();
        
        // Describe roll
        if (Math.abs(roll) < 5) {
            sb.append("Wings Level");
        } else if (roll < 0) {
            sb.append("Left Bank");
        } else {
            sb.append("Right Bank");
        }
        
        sb.append(" | ");
        
        // Describe pitch
        if (Math.abs(pitch) < 5) {
            sb.append("Level");
        } else if (pitch < 0) {
            sb.append("Climbing");
        } else {
            sb.append("Descending");
        }
        
        sb.append(" | ");
        
        // Describe yaw
        if (Math.abs(yaw) < 5) {
            sb.append("Straight");
        } else if (yaw < 0) {
            sb.append("Turning Left");
        } else {
            sb.append("Turning Right");
        }
        
        return sb.toString();
    }
    
    // Variables to track time, distance and speed
    private long startTime = System.currentTimeMillis();
    private double totalDistance = 0.0;
    private double currentSpeed = 0.0;
    private long lastUpdateTime = System.currentTimeMillis();
    
    /**
     * Calculates simulated speed in km/h based on current aircraft orientation
     * Speed is affected by pitch (climbing/descending) and bank angle
     * @return Speed in km/h
     */
    private double calculateSpeed(double roll, double pitch, double yaw) {
        // Base cruise speed (km/h)
        double baseSpeed = 800.0;
        
        // Adjust for pitch - climbing reduces speed, descending increases it
        double pitchFactor = 1.0 - (pitch / 180.0); // Normalized pitch effect
        
        // Bank angle reduces forward speed (energy goes to turning)
        double rollFactor = 1.0 - (Math.abs(roll) / 180.0) * 0.2; // Roll has smaller effect
        
        // Calculate current speed
        currentSpeed = baseSpeed * pitchFactor * rollFactor;
        
        // Update the distance based on time elapsed and speed
        long currentTime = System.currentTimeMillis();
        double timeElapsedHours = (currentTime - lastUpdateTime) / 3600000.0; // Convert ms to hours
        totalDistance += currentSpeed * timeElapsedHours;
        lastUpdateTime = currentTime;
        
        return currentSpeed;
    }
    
    /**
     * Returns the total distance traveled in km
     * @return Distance in km
     */
    private double calculateDistance() {
        return totalDistance;
    }
    
    /**
     * Renders the complete panel to console
     */
    public void render() {
        StringBuilder sb = new StringBuilder();
        
        for (int y = 0; y < PANEL_HEIGHT; y++) {
            for (int x = 0; x < PANEL_WIDTH; x++) {
                char c = displayBuffer[y][x];
                String color = colorBuffer[y][x];
                
                if (colorEnabled && !color.isEmpty()) {
                    sb.append(color).append(c).append(RESET);
                } else {
                    sb.append(c);
                }
            }
            sb.append('\n');
        }
        
        // Add command reference at the bottom - only quit option for autonomous mode
        if (colorEnabled) {
            sb.append(GRAY).append("AUTONOMOUS MODE - Press 'q' to quit").append(RESET);
        } else {
            sb.append("AUTONOMOUS MODE - Press 'q' to quit");
        }
        
        System.out.println(sb.toString());
    }
}
