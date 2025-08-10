/*
 * Copyright (C) 2025 Shivaji Patil, College of the North Atlantic
 * All rights reserved.
 * 
 * Aircraft Simulation Project
 */

/**
 * A ultra-stable version of DirectionControl with extreme dampening parameters
 */
public class DirectionControlStable extends DirectionControl {
    
    /**
     * Constructor for a hyper-stable direction control with pre-defined physics parameters
     * @param name The name of the control axis
     * @param min The minimum allowable value
     * @param max The maximum allowable value
     */
    public DirectionControlStable(String name, double min, double max, ConfigLoader config) {
        super(name, min, max, config);
        
        // Override inertia, dampening and tolerance for extremely stable movement
        switch (name) {
            case "Roll":
                setPhysicsParameters(2.5, 0.98, 2.5);  // Higher values = more stability
                break;
            case "Pitch":
                setPhysicsParameters(2.5, 0.98, 2.5);  // Higher values = more stability
                break;
            case "Yaw":
                setPhysicsParameters(3.0, 0.99, 3.0);  // Higher values = more stability
                break;
            default:
                // Use default values
                break;
        }
    }
    
    /**
     * Set the physics parameters for this control
     * @param inertia Higher values mean slower response
     * @param dampening Higher values mean less oscillation
     * @param tolerance Higher values mean less jitter
     */
    private void setPhysicsParameters(double inertia, double dampening, double tolerance) {
        // Use reflection to access private fields since they don't have public setters
        try {
            java.lang.reflect.Field inertiaField = DirectionControl.class.getDeclaredField("inertia");
            java.lang.reflect.Field dampeningField = DirectionControl.class.getDeclaredField("dampening");
            java.lang.reflect.Field toleranceField = DirectionControl.class.getDeclaredField("tolerance");
            
            inertiaField.setAccessible(true);
            dampeningField.setAccessible(true);
            toleranceField.setAccessible(true);
            
            inertiaField.set(this, inertia);
            dampeningField.set(this, dampening);
            toleranceField.set(this, tolerance);
        } catch (Exception e) {
            System.err.println("Error setting stable physics parameters: " + e.getMessage());
        }
    }
}
