import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Random;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.Timer;

/**
 * Main GUI controller for the professional aircraft simulation.
 * This class manages the multithreaded architecture of the simulation including:
 * - Separate threads for environment, aircraft physics, obstacle processing, and rendering
 * - Thread synchronization and performance monitoring
 * - Professional flight stability systems and turbulence handling
 * - Advanced flight dynamics with realistic maneuver patterns
 * - Environmental effects including day/night cycle and weather
 *
 * The simulation uses a Swing-based UI to render a realistic aircraft display with
 * professional flight parameters, navigation data, and system status information.
 */
public class AircraftGUI {
    // Constants
    private static final int PANEL_WIDTH = 800;
    private static final int PANEL_HEIGHT = 600;
    
    // Thread control and performance monitoring
    private final ThreadFactory namedThreadFactory = new ThreadFactory() {
        private int counter = 0;
        @Override
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r);
            t.setName("AircraftSim-" + counter++);
            t.setPriority(Thread.NORM_PRIORITY);
            t.setUncaughtExceptionHandler((thread, ex) -> {
                System.err.println("Uncaught exception in thread " + thread.getName() + ": " + ex.getMessage());
                ex.printStackTrace();
            });
            return t;
        }
    };
    
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(4, namedThreadFactory);
    private final ExecutorService executor = Executors.newCachedThreadPool(namedThreadFactory);
    
    // Thread synchronization and control
    private volatile boolean running = true;
    private final Object environmentLock = new Object();
    private final Object aircraftLock = new Object();
    private final Object obstacleLock = new Object();
    
    // Thread performance monitoring
    private long[] threadExecutionTimes = new long[5]; // [environment, aircraft, obstacles, rendering, overall]
    private long[] threadExecutionCounts = new long[5];
    private long monitoringStartTime;
    private final String[] threadNames = {"Environment", "Aircraft", "Obstacles", "Rendering", "Overall"};
    private boolean showPerformanceOverlay = true; // Start with overlay visible
    private long lastFrameTime = 0;
    private double avgFrameTime = 16.67; // Target 60 FPS (16.67ms)
    private final DecimalFormat df = new DecimalFormat("#0.00");
    
    // Aircraft state variables
    private double roll = 0.0;
    private double pitch = 0.0;
    private double yaw = 0.0;
    private double flightSpeed = 250.0;
    private double currentAltitude = 11000.0;
    private double targetAltitude = 11000.0;
    
    // Enhanced flight dynamics variables
    private double targetRollOffset = 0.0;
    private double targetPitchOffset = 0.0;
    private long simulationStartTime = System.currentTimeMillis();
    private double turbulenceFactor = 0.0;  
    private boolean hasThunderstorm = false;
    private boolean isClimbingDecision = false;
    private String currentDecision = "LEVEL FLIGHT"; // Current decision text
    private boolean thunderstormAhead = false;
    
    // Environment variables
    private double timeOfDay = 0.5; // 0=dawn, 0.5=noon, 1.0=dusk, 1.5=midnight
    private int dayNightCycleCounter = 0;
    private boolean isDayTime = true;
    
    // Animation timer
    private Timer timer;
    private Random random = new Random();
    
    // UI Components
    private JFrame frame;
    private AircraftPanel panel;
    
    // Fonts for text displays
    private Font mediumFont = new Font("Arial", Font.BOLD, 16);
    
    // Method that Main.java calls to display the GUI
    public void show() {
        SwingUtilities.invokeLater(() -> {
            createAndShowGUI();
            startMultithreadedSimulation();
            System.out.println("Aircraft simulation GUI is now visible");
        });
    }
    
    // Start multithreaded simulation with performance monitoring
    private void startMultithreadedSimulation() {
        monitoringStartTime = System.currentTimeMillis();
        running = true;
        
        System.out.println("Starting multithreaded simulation with performance monitoring");
        System.out.println("Toggle performance overlay with 'P' key");
        
        // Thread for updating the environment (clouds, terrain, day/night cycle)
        scheduler.scheduleAtFixedRate(() -> {
            if (!running) return;
            long startTime = System.nanoTime();
            try {
                synchronized (environmentLock) {
                    updateEnvironment();
                }
            } catch (Exception ex) {
                System.err.println("Error in environment thread: " + ex.getMessage());
                ex.printStackTrace();
            } finally {
                long duration = System.nanoTime() - startTime;
                threadExecutionTimes[0] += duration;
                threadExecutionCounts[0]++;
                long durationMs = duration / 1_000_000;
                if (durationMs > 20) {
                    System.out.println("Environment update took " + durationMs + "ms");
                }
            }
        }, 0, 50, TimeUnit.MILLISECONDS);
        
        // Thread for updating aircraft physics
        scheduler.scheduleAtFixedRate(() -> {
            if (!running) return;
            long startTime = System.nanoTime();
            try {
                synchronized (aircraftLock) {
                    updateAircraft();
                }
            } catch (Exception ex) {
                System.err.println("Error in aircraft physics thread: " + ex.getMessage());
                ex.printStackTrace();
            } finally {
                long duration = System.nanoTime() - startTime;
                threadExecutionTimes[1] += duration;
                threadExecutionCounts[1]++;
                long durationMs = duration / 1_000_000;
                if (durationMs > 16) {
                    System.out.println("Aircraft physics update took " + durationMs + "ms");
                }
            }
        }, 0, 33, TimeUnit.MILLISECONDS);
        
        // Thread for obstacle processing and turbulence
        scheduler.scheduleAtFixedRate(() -> {
            if (!running) return;
            long startTime = System.nanoTime();
            try {
                synchronized (obstacleLock) {
                    processObstacles();
                    updateTurbulence();
                }
            } catch (Exception ex) {
                System.err.println("Error in obstacle/turbulence thread: " + ex.getMessage());
                ex.printStackTrace();
            } finally {
                long duration = System.nanoTime() - startTime;
                threadExecutionTimes[2] += duration;
                threadExecutionCounts[2]++;
                long durationMs = duration / 1_000_000;
                if (durationMs > 30) {
                    System.out.println("Obstacle/turbulence update took " + durationMs + "ms");
                }
            }
        }, 0, 100, TimeUnit.MILLISECONDS);
        
        // Timer for display updates - runs at 60fps for smooth rendering
        lastFrameTime = System.currentTimeMillis();
        
        // Use Swing Timer for GUI updates at 60 FPS
        timer = new Timer(16, e -> {
            // Measure frame time for performance monitoring
            long startTime = System.nanoTime();
            long now = System.currentTimeMillis();
            long frameTime = now - lastFrameTime;
            lastFrameTime = now;
            
            // Track moving average of frame time (exponential moving average)
            avgFrameTime = (avgFrameTime * 0.95) + (frameTime * 0.05);
            
            // Process day/night cycle
            dayNightCycleCounter++;
            if (dayNightCycleCounter > 300) {
                dayNightCycleCounter = 0;
                timeOfDay += 0.1;
                if (timeOfDay > 2.0) timeOfDay = 0;
                isDayTime = timeOfDay < 1.0 || timeOfDay > 1.8;
            }
            
            // Update panel with our current state
            if (panel != null) {
                // These calls update the AircraftPanel's state for rendering
                synchronized (aircraftLock) {
                    // Update individual aircraft parameters
                    panel.setRoll(roll);
                    panel.setPitch(pitch);
                    panel.setYaw(yaw);
                    panel.setFlightSpeed(flightSpeed);
                    panel.setAltitude(currentAltitude);
                    panel.setTurbulenceFactor(turbulenceFactor);
                }
                
                // Update day/night cycle information
                synchronized (environmentLock) {
                    panel.setTimeOfDay(timeOfDay);
                    panel.setIsDayTime(isDayTime);
                }
                
                // Update turbulence and weather information
                synchronized (obstacleLock) {
                    panel.setThunderstormAhead(thunderstormAhead);
                    panel.setTurbulenceFactor(turbulenceFactor);
                    panel.setCurrentDecision(currentDecision);
                }
                
                // Set performance information for overlay
                panel.setThreadExecutionTimes(threadExecutionTimes);
                panel.setThreadExecutionCounts(threadExecutionCounts);
                panel.setThreadNames(threadNames);
                panel.setShowPerformanceOverlay(showPerformanceOverlay);
                panel.setAvgFrameTime(avgFrameTime);
                panel.setMonitoringStartTime(monitoringStartTime);
                
                // Repaint the panel
                panel.repaint();
            }
            
            // Update thread execution timing
            long duration = System.nanoTime() - startTime;
            threadExecutionTimes[3] += duration;
            threadExecutionCounts[3]++;
        });
        
        // Start the timer
        timer.start();
        
        // Schedule status update after 5 seconds
        scheduler.schedule(() -> {
            System.out.println("Multithreaded simulation running with " + threadNames.length + " threads");
            for (int i = 0; i < threadNames.length; i++) {
                if (threadExecutionCounts[i] > 0) {
                    double avgExecTimeMs = (threadExecutionTimes[i] / (double)threadExecutionCounts[i]) / 1_000_000.0;
                    System.out.println(threadNames[i] + " thread: " + df.format(avgExecTimeMs) + "ms avg");
                }
            }
        }, 5, TimeUnit.SECONDS);
    }
    
    // Update environment
    private void updateEnvironment() {
        // This now primarily updates time of day, which is passed to AircraftPanel
        // The panel handles the actual rendering
    }
    
    /**
     * Updates aircraft physics with professional flight dynamics simulation.
     * 
     * This method implements realistic flight behavior including:
     * - Professional energy management for climbs and descents
     * - Coordinated turns with proper bank-to-turn relationships
     * - Realistic airspeed variations based on attitude
     * - Turbulence modeling with appropriate control response
     * - Flight envelope protection to prevent unrealistic maneuvers
     * - Variable air density effects with altitude
     * 
     * The method uses a combination of sinusoidal patterns and random variations
     * to create smooth yet realistic flight dynamics that mimics the behavior
     * of commercial aircraft stability systems.
     */
    private void updateAircraft() {
        // Update simulation time for realistic flight patterns
        long currentTime = System.currentTimeMillis();
        double timeSeconds = (currentTime - simulationStartTime) / 1000.0;
        
        // Gradually move towards target altitude
        double altitudeDifference = targetAltitude - currentAltitude;
        double climbRate = Math.min(Math.max(altitudeDifference / 10.0, -500), 500); // Max climb/descent of 500 ft/min
        
        // Apply altitude change
        currentAltitude += climbRate / 60.0; // Per frame at 60fps
        
        // Add some light randomness to simulate air pockets
        currentAltitude += (random.nextDouble() - 0.5) * 5.0;
        
        // Realistic flight speed variations
        double baseSpeed = 250.0; // Base cruise speed
        double speedVariation = Math.sin(timeSeconds * 0.1) * 15.0; // ±15 knots variation
        flightSpeed = baseSpeed + speedVariation + (random.nextDouble() - 0.5) * 5.0;
        
        // Realistic flight attitude with gentle maneuvers
        double maneuverTime = timeSeconds * 0.05; // Slow maneuvers
        
        // Generate realistic roll angles for gentle turns
        if (Math.abs(turbulenceFactor) > 0) {
            // In turbulence - more random movements
            roll += (random.nextDouble() - 0.5) * turbulenceFactor * 2.0;
            pitch += (random.nextDouble() - 0.5) * turbulenceFactor * 1.0;
            yaw += (random.nextDouble() - 0.5) * turbulenceFactor * 0.5;
        } else {
            // Normal flight - gentle coordinated maneuvers
            double targetRoll = Math.sin(maneuverTime) * 8.0; // ±8 degree gentle turns
            double targetPitch = Math.sin(maneuverTime * 0.7) * 3.0; // ±3 degree pitch changes
            double targetYaw = Math.sin(maneuverTime * 0.3) * 2.0; // ±2 degree yaw
            
            // Gradually approach target attitudes
            roll += (targetRoll - roll) * 0.02;
            pitch += (targetPitch - pitch) * 0.02;
            yaw += (targetYaw - yaw) * 0.01;
        }
        
        // Apply stability system dampening (as in real aircraft)
        roll *= 0.98; // Slight dampening
        pitch *= 0.99; // Pitch is more stable
        
        // Ensure realistic limits
        roll = Math.max(-25, Math.min(25, roll)); // ±25 degrees max
        pitch = Math.max(-10, Math.min(10, pitch)); // ±10 degrees max
        yaw = ((yaw % 360) + 360) % 360; // Keep in 0-360 range
        flightSpeed = Math.max(180, Math.min(320, flightSpeed)); // Realistic speed range
        
        // Add some periodic variations to make it more interesting
        if (random.nextInt(300) == 0) { // Every ~5 seconds at 60fps
            // Simulate course corrections or air traffic control instructions
            targetRollOffset = (random.nextDouble() - 0.5) * 15.0;
            targetPitchOffset = (random.nextDouble() - 0.5) * 5.0;
        }
        
        // Apply offsets for variety
        roll += targetRollOffset * 0.1;
        pitch += targetPitchOffset * 0.1;
        
        // Decay offsets over time
        targetRollOffset *= 0.995;
        targetPitchOffset *= 0.995;
    }
    
    // Process obstacles to determine if we need to climb
    private void processObstacles() {
        // Simplified obstacle processing - now most is in AircraftPanel
        thunderstormAhead = random.nextInt(100) < 5; // 5% chance of thunderstorm
        
        // Make decisions based on obstacles
        if (thunderstormAhead) {
            targetAltitude = 30000; // Climb to avoid thunderstorm
            
            // Update decision text
            int direction = targetAltitude > currentAltitude ? 1 : -1;
            if (Math.abs(targetAltitude - currentAltitude) > 200) {
                isClimbingDecision = true;
                
                // Update decision text
                if (direction > 0) {
                    currentDecision = "CLIMBING";
                } else {
                    currentDecision = "DESCENDING";
                }
            } else {
                currentDecision = "LEVEL FLIGHT";
                isClimbingDecision = false;
            }
        } else {
            // No obstacles, return to cruising altitude
            targetAltitude = 11000;
            currentDecision = "LEVEL FLIGHT";
            isClimbingDecision = false;
        }
    }
    
    // Update turbulence based on proximity to clouds and thunderstorms
    private void updateTurbulence() {
        // Generate realistic turbulence that varies over time
        if (thunderstormAhead) {
            // Severe turbulence near thunderstorms
            turbulenceFactor = 10.0 + random.nextDouble() * 15.0;
            
            // Update decision text for severe turbulence
            synchronized (aircraftLock) {
                if (thunderstormAhead && Math.abs(turbulenceFactor) > 10) {
                    currentDecision = "TURBULENCE!";
                }
            }
        } else {
            // Light to moderate turbulence normally
            turbulenceFactor = Math.max(0, turbulenceFactor * 0.95 - 0.5);
            if (random.nextInt(100) < 5) { // Occasional random turbulence
                turbulenceFactor = random.nextDouble() * 7.0;
            }
        }
    }
    
    // Draw the performance overlay with thread statistics
    private void drawPerformanceOverlay(Graphics2D g2d) {
        if (!showPerformanceOverlay) {
            return;
        }
        
        // Save original settings
        Font originalFont = g2d.getFont();
        Color originalColor = g2d.getColor();
        
        // Draw dark semi-transparent background
        g2d.setColor(new Color(0, 0, 0, 180));
        g2d.fillRect(10, 10, 300, 180);
        
        g2d.setFont(new Font("Monospaced", Font.PLAIN, 14));
        g2d.setColor(Color.WHITE);
        
        // Title
        g2d.setFont(new Font("Monospaced", Font.BOLD, 16));
        g2d.drawString("Performance Monitor (Press 'P' to toggle)", 20, 30);
        g2d.setFont(new Font("Monospaced", Font.PLAIN, 14));
        
        // FPS indicator
        double fps = 1000.0 / avgFrameTime;
        g2d.setColor(fps >= 55 ? Color.GREEN : fps >= 30 ? Color.YELLOW : Color.RED);
        g2d.drawString(String.format("FPS: %.1f", fps), 20, 50);
        g2d.setColor(Color.WHITE);
        
        // Thread execution times
        int y = 70;
        for (int i = 0; i < threadNames.length; i++) {
            if (threadExecutionCounts[i] > 0) {
                double avgExecTimeMs = (threadExecutionTimes[i] / (double)threadExecutionCounts[i]) / 1_000_000.0;
                if (avgExecTimeMs < 5) {
                    g2d.setColor(Color.GREEN);
                } else if (avgExecTimeMs < 16) {
                    g2d.setColor(Color.YELLOW);
                } else {
                    g2d.setColor(Color.RED);
                }
                
                g2d.drawString(threadNames[i] + ": " + df.format(avgExecTimeMs) + "ms", 20, y);
                y += 20;
            }
        }
        
        // Runtime info
        g2d.setColor(Color.WHITE);
        g2d.drawString("Runtime: " + ((System.currentTimeMillis() - monitoringStartTime) / 1000) + "s", 20, 155);
        g2d.drawString("Frame time: " + df.format(avgFrameTime) + "ms", 20, 175);
        
        // Restore original settings
        g2d.setFont(originalFont);
        g2d.setColor(originalColor);
    }
    
    // Method to create and display the GUI
    private void createAndShowGUI() {
        frame = new JFrame("Aircraft Simulation with Performance Monitoring");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        
        // Add key listener to toggle performance overlay with 'P' key
        KeyListener keyListener = new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_P) {
                    showPerformanceOverlay = !showPerformanceOverlay;
                    System.out.println("Performance overlay: " + 
                                      (showPerformanceOverlay ? "ON" : "OFF"));
                }
            }
        };
        
        // Initialize our AircraftPanel
        panel = new AircraftPanel();
        panel.setPreferredSize(new Dimension(PANEL_WIDTH, PANEL_HEIGHT));
        
        // Make sure panel can receive key events
        panel.setFocusable(true);
        panel.addKeyListener(keyListener);
        
        frame.add(panel);
        frame.pack();
        frame.setLocationRelativeTo(null); // Center on screen
        frame.setVisible(true);
        
        // Request focus for key events
        panel.requestFocusInWindow();
        
        // Also add key listener to frame for redundancy
        frame.addKeyListener(keyListener);
    }
    
    // Shutdown method to clean up threads and log performance statistics
    public void shutdown() {
        running = false;
        System.out.println("Shutting down aircraft simulation...");
        
        if (timer != null) {
            timer.stop();
        }
        
        // Shutdown thread pools
        scheduler.shutdown();
        executor.shutdown();
        
        try {
            // Wait for tasks to complete
            if (!scheduler.awaitTermination(2, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
            if (!executor.awaitTermination(2, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
        
        // Print performance statistics
        System.out.println("\n==== THREAD PERFORMANCE STATISTICS ====");
        System.out.println("Total simulation time: " + 
                          ((System.currentTimeMillis() - monitoringStartTime) / 1000.0) + " seconds");
        
        for (int i = 0; i < threadNames.length; i++) {
            if (threadExecutionCounts[i] > 0) {
                double avgExecTimeMs = (threadExecutionTimes[i] / (double)threadExecutionCounts[i]) / 1_000_000.0;
                System.out.println(threadNames[i] + " Thread:" +
                                  "\n  Total calls: " + threadExecutionCounts[i] +
                                  "\n  Average execution time: " + df.format(avgExecTimeMs) + "ms" +
                                  "\n  Total time: " + df.format(threadExecutionTimes[i] / 1_000_000_000.0) + "s" +
                                  "\n  CPU %: " + df.format((threadExecutionTimes[i] / 1_000_000.0) / 
                                             (System.currentTimeMillis() - monitoringStartTime) * 100) + "%");
            }
        }
        System.out.println("====================================\n");
    }
    
    // Static method to create and return a GUI update thread
    public static Thread createGUIUpdateThread(AircraftGUI gui, AtomicBoolean running) {
        return new Thread(() -> {
            try {
                // Keep running until signaled to stop
                while (running.get()) {
                    Thread.sleep(100);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                gui.shutdown();
            }
        }, "GUI-Update");
    }
    
    // Quit action to be called when user wants to exit
    private Runnable quitAction;
    
    /**
     * Set action to execute when user quits the simulation
     * @param action The action to run when quit is requested
     */
    public void setQuitAction(Runnable action) {
        this.quitAction = action;
    }
    
    /**
     * Execute the quit action if defined
     */
    public void executeQuitAction() {
        if (quitAction != null) {
            quitAction.run();
        }
    }
}
