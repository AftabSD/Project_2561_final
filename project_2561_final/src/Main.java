/*
 * Copyright (C) 2025 Shivaji Patil, College of the North Atlantic
 * All rights reserved.
 * 
 * Aircraft Simulation Project
 */

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Random;
import java.util.Scanner;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Configuration loader class that reads parameters from a properties file
 */
class ConfigLoader {
    private Properties properties;

    public ConfigLoader(String configFile) {
        properties = new Properties();
        try (FileInputStream fis = new FileInputStream(configFile)) {
            properties.load(fis);
            System.out.println("Loaded configuration from " + configFile);
        } catch (IOException e) {
            System.err.println("Error loading configuration: " + e.getMessage());
            System.out.println("Using default values");
        }
    }

    public double getDouble(String key, double defaultValue) {
        String value = properties.getProperty(key);
        if (value != null) {
            try {
                return Double.parseDouble(value);
            } catch (NumberFormatException e) {
                System.err.println("Invalid number in config for " + key + ": " + value);
            }
        }
        return defaultValue;
    }

    public int getInt(String key, int defaultValue) {
        String value = properties.getProperty(key);
        if (value != null) {
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                System.err.println("Invalid integer in config for " + key + ": " + value);
            }
        }
        return defaultValue;
    }

    public String getString(String key, String defaultValue) {
        return properties.getProperty(key, defaultValue);
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        String value = properties.getProperty(key);
        if (value != null) {
            return Boolean.parseBoolean(value);
        }
        return defaultValue;
    }
}

/**
 * Class that shows the current values of the direction controls
 * and displays them using ASCII progress bars and color-coding
 */
class ShowValues {
    private String axis;
    private double expected;
    private double actual;
    private double min;
    private double max;
    private boolean colorize;
    private int displayWidth;
    private DirectionControl associatedControl;

    public ShowValues(String axis, double min, double max, boolean colorize, int displayWidth, DirectionControl control) {
        this.axis = axis;
        this.min = min;
        this.max = max;
        this.colorize = colorize;
        this.displayWidth = displayWidth;
        this.associatedControl = control;
    }

    /**
     * Update the expected and actual values
     */
    public void update(double expected, double actual) {
        this.expected = expected;
        this.actual = actual;
    }

    /**
     * Display the current values with a progress bar representation
     */
    public void display() {
        // ANSI color codes
        final String RESET = "\u001B[0m";
        final String RED = "\u001B[31m";
        final String GREEN = "\u001B[32m";
        final String YELLOW = "\u001B[33m";
        final String BLUE = "\u001B[34m";

        // Choose axis color
        String axisColor = BLUE;  // Default: Roll is blue
        if (axis.equals("Pitch")) axisColor = GREEN;
        if (axis.equals("Yaw")) axisColor = YELLOW;

        // Calculate deviation and decide deviation color
        double deviation = expected - actual;
        String deviationColor = GREEN;  // Good (small deviation)
        if (Math.abs(deviation) > 5.0) deviationColor = YELLOW;  // Warning
        if (Math.abs(deviation) > 10.0) deviationColor = RED;    // Critical

        // Calculate positions for the progress bar
        int totalWidth = displayWidth;
        double range = max - min;
        int expectedPos = (int)((expected - min) / range * totalWidth);
        int actualPos = (int)((actual - min) / range * totalWidth);
        expectedPos = Math.max(0, Math.min(expectedPos, totalWidth - 1));
        actualPos = Math.max(0, Math.min(actualPos, totalWidth - 1));

        // Create the progress bar
        StringBuilder bar = new StringBuilder("[");
        for (int i = 0; i < totalWidth; i++) {
            if (i == expectedPos && i == actualPos) {
                // Both expected and actual at same position
                bar.append(colorize ? deviationColor + "X" + RESET : "X");
            } else if (i == expectedPos) {
                // Expected position
                bar.append(colorize ? GREEN + "E" + RESET : "E");
            } else if (i == actualPos) {
                // Actual position
                bar.append(colorize ? deviationColor + "A" + RESET : "A");
            } else {
                // Empty space
                bar.append("-");
            }
        }
        bar.append("]");

        // Create the output line
        String displayText = String.format(
                "%s: Expected: %6.2f, Actual: %6.2f, Deviation: %6.2f  %s",
                axis, expected, actual, deviation, bar.toString()
        );

        // Apply colors if enabled
        if (colorize) {
            String coloredAxis = axisColor + axis + RESET;
            String coloredDeviation = deviationColor + String.format("%.2f", deviation) + RESET;
            displayText = String.format(
                    "%s: Expected: %6.2f, Actual: %6.2f, Deviation: %s  %s",
                    coloredAxis, expected, actual, coloredDeviation, bar.toString()
            );
        }

        System.out.println(displayText);

        // Display simple correction mechanism information directly with the control data
        if (associatedControl != null) {
            String correctionStatus;
            double velocity = associatedControl.getVelocity();
            double tolerance = associatedControl.getTolerance();

            if (Math.abs(deviation) <= tolerance) {
                correctionStatus = "Within tolerance";
            } else if (Math.abs(velocity) < 0.1) {
                correctionStatus = "Starting correction";
            } else if (Math.signum(velocity) == Math.signum(deviation)) {
                correctionStatus = "Accelerating";
            } else {
                correctionStatus = "Decelerating";
            }

            // Single line with essential correction info
            System.out.println(String.format("  Correction: %s | Velocity: %.2f | Status: %s",
                    deviation > 0 ? "↑" : "↓", velocity, correctionStatus));
        }
    }
}

/**
 * Class that implements a direction control system for an aircraft.
 * It manages the current value, target value, and adjusts the current value
 * over time to match the target using physics-based movement.
 */
class DirectionControl {
    private String name;
    private double currentValue;
    private double targetValue;
    private double velocity;
    private double min;
    private double max;
    private double inertia;
    private double dampening;
    private double tolerance;
    private double maxStep;

    // Statistics tracking
    private double totalDeviation = 0;
    private double maxDeviation = 0;
    private int sampleCount = 0;
    private boolean trackStatistics = true;

    // Getters for correction mechanism display
    public String getName() { return name; }
    public double getInertia() { return inertia; }
    public double getDampening() { return dampening; }
    public double getTolerance() { return tolerance; }
    public double getVelocity() { return velocity; }

    /**
     * Enhanced constructor that accepts configuration parameters
     */
    public DirectionControl(String name, double min, double max, ConfigLoader config) {
        this.name = name;
        this.min = min;
        this.max = max;

        // Read configuration values with defaults if not specified
        this.inertia = config.getDouble(name.toLowerCase() + ".inertia", 1.0);
        this.dampening = config.getDouble(name.toLowerCase() + ".dampening", 0.95);
        this.tolerance = config.getDouble(name.toLowerCase() + ".tolerance", 2.0);
        this.maxStep = config.getDouble(name.toLowerCase() + ".maxStep", 3.0);

        // Initialize values
        this.currentValue = 0;
        this.targetValue = 0;
        this.velocity = 0;
    }

    /**
     * Update the current value based on physics model and target
     */
    public synchronized void update() {
        // Calculate deviation
        double deviation = targetValue - currentValue;

        // Track statistics
        if (trackStatistics) {
            totalDeviation += Math.abs(deviation);
            maxDeviation = Math.max(maxDeviation, Math.abs(deviation));
            sampleCount++;
        }

        // Log to CSV
        Main.logToCSV(name, targetValue, currentValue, velocity);

        // Skip adjustment if we're already close enough
        if (Math.abs(deviation) < tolerance && Math.abs(velocity) < 0.1) {
            velocity = 0;
            return;
        }

        // Apply forces to adjust velocity based on deviation
        velocity += deviation / inertia;

        // Apply dampening to simulate air resistance
        velocity *= dampening;

        // Limit maximum step size
        if (velocity > maxStep) velocity = maxStep;
        if (velocity < -maxStep) velocity = -maxStep;

        // Update position
        currentValue += velocity;

        // Enforce bounds
        if (currentValue < min) {
            currentValue = min;
            velocity = 0;
        } else if (currentValue > max) {
            currentValue = max;
            velocity = 0;
        }
    }

    /**
     * Get current statistics for this direction control
     */
    public Map<String, Double> getStatistics() {
        Map<String, Double> stats = new HashMap<>();
        stats.put("sampleCount", (double)sampleCount);
        stats.put("averageDeviation", sampleCount > 0 ? totalDeviation / sampleCount : 0);
        stats.put("maxDeviation", maxDeviation);
        return stats;
    }

    // Getters and setters
    public synchronized double getCurrentValue() { return currentValue; }
    public synchronized void setCurrentValue(double value) { this.currentValue = value; }

    public synchronized double getTargetValue() { return targetValue; }
    public synchronized void setTargetValue(double value) {
        // Clamp target value to valid range
        if (value < min) value = min;
        if (value > max) value = max;
        this.targetValue = value;
    }
}

/**
 * Main class for the aircraft direction control simulation.
 * It sets up the control system, starts threads for managing direction controls,
 * and handles user input.
 */
public class Main {
    /** Writer for logging output to file */
    private static PrintWriter logWriter;

    /** Writer for CSV data logging */
    static PrintWriter csvLogWriter;

    /** Statistics object to track simulation performance */
    private static Map<String, Map<String, Double>> statisticsData = new HashMap<>();

    // Direction control instances
    private static DirectionControl rollControl;
    private static DirectionControl pitchControl;
    private static DirectionControl yawControl;

    /**
     * Helper method to parse command line arguments
     */
    private static Map<String, String> parseArgs(String[] args) {
        Map<String, String> argMap = new HashMap<>();
        for (int i = 0; i < args.length; i++) {
            if (args[i].startsWith("--") && i + 1 < args.length) {
                String key = args[i].substring(2);
                String value = args[i + 1];
                argMap.put(key, value);
                i++;  // Skip the value in next iteration
            }
        }
        return argMap;
    }

    /**
     * Logs a message to the log file.
     */
    public static void logToFile(String message) {
        if (logWriter != null) {
            logWriter.println(message);
            logWriter.flush();
        }
    }

    /**
     * Logs data to the CSV file for later analysis.
     */
    public static void logToCSV(String axis, double expected, double actual, double velocity) {
        if (csvLogWriter != null) {
            double deviation = expected - actual;
            String timestamp = java.time.LocalDateTime.now().toString();
            csvLogWriter.println(String.format("%s,%s,%.2f,%.2f,%.2f,%.2f",
                    timestamp, axis, expected, actual, deviation, velocity));
            csvLogWriter.flush();
        }
    }

    /**
     * Displays the collected statistics for all direction controls
     */
    public static void displayStatistics() {
        System.out.println("\n===== SIMULATION STATISTICS =====");
        for (String axis : statisticsData.keySet()) {
            Map<String, Double> stats = statisticsData.get(axis);
            System.out.println(axis + " Statistics:");
            System.out.println("  Samples: " + stats.get("sampleCount").intValue());
            System.out.println("  Average Deviation: " + String.format("%.2f", stats.get("averageDeviation")));
            System.out.println("  Maximum Deviation: " + String.format("%.2f", stats.get("maxDeviation")));
        }
    }

    public static void main(String[] args) throws InterruptedException {
        // Parse command line arguments
        Map<String, String> params = parseArgs(args);

        // Set up configuration
        String configDir = System.getProperty("user.home") + File.separator + ".aircraft_sim";
        new File(configDir).mkdirs(); // Create directory if it doesn't exist
        
        String configFile = configDir + File.separator + "config.properties";
        ConfigLoader config = new ConfigLoader(configFile);
        
        // Set up logging
        boolean enableLogging = config.getBoolean("logging.enabled", false);
        if (enableLogging) {
            try {
                String logFile = configDir + File.separator + "simulation_" + 
                    LocalDateTime.now().toString().replace(':', '_') + ".log";
                logWriter = new PrintWriter(new FileWriter(logFile));
                
                String csvFile = configDir + File.separator + "data_" + 
                    LocalDateTime.now().toString().replace(':', '_') + ".csv";
                csvLogWriter = new PrintWriter(new BufferedWriter(new FileWriter(csvFile)));
                csvLogWriter.println("timestamp,axis,expected,actual,velocity\n"); // CSV header
                
                logToFile("Simulation started");
            } catch (IOException e) {
                System.err.println("Error setting up logging: " + e.getMessage());
            }
            rollControl = new DirectionControlStable("Roll", -180, 180, config);
        } else {
            rollControl = new DirectionControlStable("Roll", -180, 180, config);
        }

        // Create direction controls with DirectionControlStable for ultra stability
        pitchControl = new DirectionControlStable("Pitch", -90, 90, config);
        yawControl = new DirectionControlStable("Yaw", -180, 180, config);
        
        // Set up display values
        boolean colorize = config.getBoolean("display.color", true);
        int displayWidth = config.getInt("display.width", 50);
        
        // Set up visualization
        AircraftVisualizer visualizer = new AircraftVisualizer(colorize);
        
        // Create show values for tracking
        ShowValues showRoll = new ShowValues("Roll", -180, 180, colorize, displayWidth, rollControl);
        ShowValues showPitch = new ShowValues("Pitch", -90, 90, colorize, displayWidth, pitchControl);
        ShowValues showYaw = new ShowValues("Yaw", -180, 180, colorize, displayWidth, yawControl);
        
        // Clear screen and hide cursor for clean visualization
        System.out.print("\033[H\033[2J");  // Clear screen
        System.out.print("\033[?25l");       // Hide cursor
        
        // Set up turbulence flag - enable by default for autonomous mode
        AtomicBoolean turbulenceEnabled = new AtomicBoolean(true);
        
        // Set up running flag
        AtomicBoolean running = new AtomicBoolean(true);
        
        // Display welcome message for autonomous mode
        System.out.println("\n\nAUTONOMOUS AIRCRAFT SIMULATION");
        System.out.println("-----------------------------");
        System.out.println("This simulation runs completely autonomously.");
        System.out.println("All flight maneuvers are performed automatically.");
        System.out.println("Press 'q' and Enter at any time to quit the simulation.");
        System.out.println("\nStarting simulation in 3 seconds...");
        Thread.sleep(3000);
        
        // Create and start threads
        Thread userInputThread = createInputThread(rollControl, pitchControl, yawControl, turbulenceEnabled, running);
        Thread turbulenceThread = createTurbulenceThread(rollControl, pitchControl, yawControl, turbulenceEnabled, running);
        Thread automatedDemoThread = createAutomatedDemoThread(rollControl, pitchControl, yawControl);
        
        userInputThread.start();
        turbulenceThread.start();
        automatedDemoThread.start();
        
        // Create and start JSON writer thread that dumps flight parameters to JSON file
        Thread jsonWriterThread = createJSONWriterThread(rollControl, pitchControl, yawControl, running);
        jsonWriterThread.start();
        
        // Create and start the Swing GUI for displaying flight parameters
        System.out.println("Launching Swing GUI for flight parameters display...");
        AircraftGUI gui = new AircraftGUI();
        gui.show();
        
        // Create and start thread to update the GUI
        Thread guiUpdateThread = AircraftGUI.createGUIUpdateThread(gui, running);
        guiUpdateThread.start();
        
        // Set up quit action to stop the simulation
        try {
            gui.setQuitAction(() -> {
                running.set(false);
            });
            System.out.println("Quit action registered successfully.");
        } catch (Exception e) {
            System.err.println("Warning: Could not register quit action: " + e.getMessage());
            System.err.println("Simulation will continue, but you may need to use Ctrl+C to exit.");
        }
        
        System.out.println("Using Swing GUI display: writer thread dumps to JSON file, GUI reads and shows parameters.");
        
        // Initial startup message that won't get cleared
        System.out.println("\nSTARTING AIRCRAFT SIMULATION WITH DEDICATED FLIGHT ANALYTICS DISPLAY\n");
        System.out.println("Loading configuration...");
        System.out.println("Initializing flight dynamics...");
        System.out.println("Starting analytics display thread...");
        System.out.println("\nPress 'q' to quit the simulation when you want to stop.\n");
        
        // Main simulation loop
        try {
            System.out.println("Simulation active - check analytics display...");
            
            // Wait for quit command
            while (running.get()) {
                // Update direction controls with physics
                rollControl.update();
                pitchControl.update();
                yawControl.update();
                
                // Small sleep to reduce CPU usage
                Thread.sleep(50);
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            // Interrupt the JSON writer and GUI update threads
            jsonWriterThread.interrupt();
            guiUpdateThread.interrupt();
            
            // Show cursor again when exiting
            System.out.print("\033[?25h"); // Show cursor
            
            // Close log writers if open
            if (logWriter != null) {
                logWriter.close();
            }
            if (csvLogWriter != null) {
                csvLogWriter.close();
            }
            
            // Interrupt other threads
            userInputThread.interrupt();
            turbulenceThread.interrupt();
            automatedDemoThread.interrupt();
            
            System.out.println("\nSimulation terminated. Thank you for flying with us!");
        }


        // Collect and display statistics
        statisticsData.put("Roll", rollControl.getStatistics());
        statisticsData.put("Pitch", pitchControl.getStatistics());
        statisticsData.put("Yaw", yawControl.getStatistics());
        displayStatistics();

        // Close log files
        closeLogFiles();
    }

    private static void updateAndDisplayControl(ShowValues display, DirectionControl control) {
        display.update(control.getTargetValue(), control.getCurrentValue());
    }
    
    private static void createDefaultConfig(String configFile) {
        try (PrintWriter configWriter = new PrintWriter(new FileWriter(configFile))) {
            configWriter.println("# Aircraft Control Simulation Configuration");
            configWriter.println("# Created: " + LocalDateTime.now());
            configWriter.println();
            configWriter.println("# Axis inertia values");
            configWriter.println("roll.inertia=1.2");
            configWriter.println("pitch.inertia=1.2");
            configWriter.println("yaw.inertia=1.5");
            configWriter.println();
            configWriter.println("# Dampening factors");
            configWriter.println("roll.dampening=0.97");
            configWriter.println("pitch.dampening=0.97");
            configWriter.println("yaw.dampening=0.95");
            configWriter.println();
            configWriter.println("# Display settings");
            configWriter.println("display.width=40");
            configWriter.println("display.colorize=true");
            configWriter.println("display.updateInterval=100");
            configWriter.println();
            configWriter.println("# Logging settings");
            configWriter.println("logging.csv.enabled=true");
            System.out.println("Created default configuration file: " + configFile);
        } catch (IOException e) {
            System.err.println("Error creating configuration file: " + e.getMessage());
        }
    }

    private static void initializeLogFiles(ConfigLoader config) {
        try {
            logWriter = new PrintWriter(new BufferedWriter(new FileWriter("PlaneLog.txt")));

            // Initialize CSV logging if enabled
            boolean enableCSV = config.getBoolean("logging.csv.enabled", true);
            if (enableCSV) {
                csvLogWriter = new PrintWriter(new BufferedWriter(new FileWriter("PlaneData.csv")));
                // Write CSV header
                csvLogWriter.println("Timestamp,Axis,ExpectedValue,ActualValue,Deviation,Velocity");
            }
        } catch (IOException e) {
            System.err.println("Error opening log files: " + e.getMessage());
        }
    }

    private static void closeLogFiles() {
        if (logWriter != null) {
            logWriter.close();
        }
        if (csvLogWriter != null) {
            csvLogWriter.close();
        }
    }

    /**
     * Creates a thread that only accepts input to stop the execution
     * Simulation runs completely autonomously
     */
    private static Thread createInputThread(DirectionControl roll, DirectionControl pitch, DirectionControl yaw,
                                     AtomicBoolean turbulenceEnabled, AtomicBoolean running) {
        return new Thread(() -> {
            try (Scanner scanner = new Scanner(System.in)) {
                System.out.println("\nAUTONOMOUS SIMULATION MODE");
                System.out.println("Press 'q' to quit at any time");
                
                while (running.get()) {
                    if (scanner.hasNextLine()) {
                        String input = scanner.nextLine().trim().toLowerCase();
                        if (input.equals("q")) {
                            System.out.println("Stopping simulation...");
                            running.set(false);
                            break;
                        } else {
                            System.out.println("Press 'q' to quit the simulation");
                        }
                    }
                    
                    // Small sleep to prevent tight loop
                    try {
                        Thread.sleep(100);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        });
    }
    
    /**
     * Creates a thread that applies turbulence to the aircraft
     */
    private static Thread createTurbulenceThread(DirectionControl roll, DirectionControl pitch, DirectionControl yaw,
                                         AtomicBoolean turbulenceEnabled, AtomicBoolean running) {
        return new Thread(() -> {
            Random random = new Random();

            while (running.get()) {
                try {
                    // Only apply turbulence if enabled
                    if (turbulenceEnabled.get()) {
                        // Create random jitter values to simulate turbulence
                        double rollJitter = (random.nextDouble() - 0.5) * 2.0;
                        double pitchJitter = (random.nextDouble() - 0.5) * 1.5;
                        double yawJitter = (random.nextDouble() - 0.5) * 1.0;

                        // Apply jitter
                        roll.setCurrentValue(roll.getCurrentValue() + rollJitter);
                        pitch.setCurrentValue(pitch.getCurrentValue() + pitchJitter);
                        yaw.setCurrentValue(yaw.getCurrentValue() + yawJitter);
                    }

                    Thread.sleep(200);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });
    }
    
    /**
     * Creates a thread that writes flight data to a JSON file
     */
    private static Thread createJSONWriterThread(DirectionControl roll, DirectionControl pitch, DirectionControl yaw,
                                           AtomicBoolean running) {
        return new Thread(() -> {
            // Track timing and distance traveled
            long startTime = System.currentTimeMillis();
            long lastUpdateTime = startTime;
            double totalDistance = 25.0; // Start with a larger non-zero distance for immediate visibility
            
            // Flight data update loop
            try {
                while (running.get()) {
                    // Calculate elapsed time since last update in seconds
                    long currentTime = System.currentTimeMillis();
                    double elapsedTime = (currentTime - lastUpdateTime) / 1000.0;
                    lastUpdateTime = currentTime;
                    
                    // Calculate speed based on orientation
                    double baseSpeed = 2400.0; // Cruise speed in km/h
                    double pitchFactor = 1.0 - (Math.abs(pitch.getCurrentValue()) / 45.0) * 0.3;
                    double rollFactor = 1.0 - (Math.abs(roll.getCurrentValue()) / 90.0) * 0.2;
                    double currentSpeed = baseSpeed * pitchFactor * rollFactor;
                    
                    // Calculate distance traveled - ensure continuous movement
                    double distanceDelta = (currentSpeed / 3600.0) * elapsedTime; // km/h * (s / 3600) = km
                    totalDistance += distanceDelta;
                    
                    // Apply a time acceleration factor to the distance for better visibility
                    double displayDistance = totalDistance * 15; // Show 15x the actual simulation distance for more noticeable movement
                    
                    // Get flight status - always use a proper flight status string
                    String status = getFlightStatus(roll.getCurrentValue(), pitch.getCurrentValue(), yaw.getCurrentValue());
                    
                    // Never use "Initializing" as a status
                    if (status.equals("Initializing") || status.isEmpty()) {
                        status = "Wings Level | Level | Straight";
                    }
                    
                    // Write all flight data to JSON file
                    // Fixed altitude at 11000 feet for high altitude flight
                    double altitude = 11000.0;
                    
                    FlightDataJSON.writeFlightData(
                        roll.getCurrentValue(), pitch.getCurrentValue(), yaw.getCurrentValue(),
                        roll.getTargetValue(), pitch.getTargetValue(), yaw.getTargetValue(),
                        currentSpeed, displayDistance, status, altitude);
                    
                    // Sleep to control update rate (10 Hz - faster than display for smooth data)
                    Thread.sleep(100);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.out.println("JSON writer thread interrupted.");
            }
        });
    }
    
    /**
     * Determines flight status based on roll, pitch and yaw
     */
    private static String getFlightStatus(double roll, double pitch, double yaw) {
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
    
    /**
     * Creates a thread that automatically demonstrates various flight maneuvers
     * without requiring user input - using ultra-gentle transitions
     */
    private static Thread createAutomatedDemoThread(DirectionControl roll, DirectionControl pitch, DirectionControl yaw) {
        return new Thread(() -> {
            try {
                // Allow time for the simulation to start
                Thread.sleep(3000); // Longer initial delay
                System.out.println("\nStarting automated flight demonstration with ultra-gentle maneuvers...");
                
                // Start with extended stable level flight
                roll.setTargetValue(0);
                pitch.setTargetValue(0);
                yaw.setTargetValue(0);
                Thread.sleep(8000);  // 8 seconds of stable flight
                
                while (true) {
                    // Stage 1: Level flight
                    System.out.println("\nDemonstrating: Level flight");
                    roll.setTargetValue(0);
                    pitch.setTargetValue(0);
                    yaw.setTargetValue(0);
                    Thread.sleep(8000); // Long stable period
                    
                    // Stage 2: Ultra-gentle right turn (minimal values)
                    System.out.println("\nDemonstrating: Ultra-gentle right turn");
                    roll.setTargetValue(2);  // Extremely gentle bank angle (was 5)
                    pitch.setTargetValue(0); // No pitch
                    yaw.setTargetValue(2);   // Minimal yaw (was 5)
                    Thread.sleep(12000);     // Extended hold for observation
                    
                    // Back to level
                    roll.setTargetValue(0);
                    pitch.setTargetValue(0);
                    yaw.setTargetValue(0);
                    Thread.sleep(8000);
                    
                    // Stage 3: Ultra-gentle left turn
                    System.out.println("\nDemonstrating: Ultra-gentle left turn");
                    roll.setTargetValue(-2); // Extremely gentle bank angle (was -5)
                    pitch.setTargetValue(0); // No pitch
                    yaw.setTargetValue(-2);  // Minimal yaw (was -5)
                    Thread.sleep(12000);     // Extended hold for observation
                    
                    // Back to level
                    roll.setTargetValue(0);
                    pitch.setTargetValue(0);
                    yaw.setTargetValue(0);
                    Thread.sleep(8000);
                    
                    // Stage 4: Very gentle climb
                    System.out.println("\nDemonstrating: Very gentle climb");
                    roll.setTargetValue(0);
                    pitch.setTargetValue(-5); // Minimal pitch up
                    yaw.setTargetValue(0);
                    Thread.sleep(10000);      // Hold for observation
                    
                    // Back to level
                    roll.setTargetValue(0);
                    pitch.setTargetValue(0);
                    yaw.setTargetValue(0);
                    Thread.sleep(8000);
                    
                    // Stage 5: Very gentle descent
                    System.out.println("\nDemonstrating: Very gentle descent");
                    roll.setTargetValue(0);
                    pitch.setTargetValue(3);  // Minimal pitch down
                    yaw.setTargetValue(0);
                    Thread.sleep(10000);      // Hold for observation
                    
                    // Return to level for a long time
                    System.out.println("\nReturning to level flight");
                    roll.setTargetValue(0);
                    pitch.setTargetValue(0);
                    yaw.setTargetValue(0);
                    Thread.sleep(10000);      // Long stable period
                } 
            } catch (InterruptedException e) {
                System.out.println("Demo thread interrupted.");
            }
        });
    }
}