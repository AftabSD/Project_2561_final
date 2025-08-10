/*
 * Copyright (C) 2025 Shivaji Patil, College of the North Atlantic
 * All rights reserved.
 * 
 * Aircraft Simulation Project
 */

import java.awt.*;
import java.awt.geom.*;
import java.util.ArrayList;

/**
 * Manages simulated 3D lighting for the aircraft simulation
 * Controls sun position, ambient light, and dynamic shadows
 */
public class LightingSystem {
    private Point sunPosition;
    private Color ambientColor;
    private Color sunColor;
    private double ambientIntensity;
    private double sunIntensity;
    private double timeOfDay; // 0-24 hour
    private ArrayList<LightSource> additionalLights;
    
    /**
     * Create a new lighting system
     */
    public LightingSystem() {
        // Default values
        this.timeOfDay = 12.0; // Noon
        this.ambientIntensity = 0.7;
        this.sunIntensity = 1.0;
        this.ambientColor = new Color(180, 180, 220); // Slightly bluish ambient light
        this.sunColor = new Color(255, 255, 200); // Slightly yellowish sun
        this.additionalLights = new ArrayList<>();
        updateSunPosition(800, 600); // Default size
    }
    
    /**
     * Update sun position based on time of day
     * @param width Panel width
     * @param height Panel height
     */
    public void updateSunPosition(int width, int height) {
        // Calculate sun position based on time of day
        // Time ranges from 0-24, with 6=sunrise, 12=noon, 18=sunset
        double angle = Math.PI * ((timeOfDay - 6) / 12.0);
        
        int sunX, sunY;
        
        if (timeOfDay >= 6 && timeOfDay <= 18) {
            // Sun is above horizon
            sunX = width / 2 + (int)(Math.cos(angle) * width);
            sunY = height - (int)(Math.sin(angle) * height);
            
            // Adjust sun color based on time
            if (timeOfDay < 8 || timeOfDay > 16) {
                // Sunrise/sunset - more orange
                sunColor = new Color(255, 200, 100);
                sunIntensity = 0.8;
            } else {
                // Midday - more yellow
                sunColor = new Color(255, 255, 200);
                sunIntensity = 1.0;
            }
            
            sunPosition = new Point(sunX, sunY);
        } else {
            // Night - no direct sun
            sunPosition = null;
            sunIntensity = 0;
            ambientIntensity = 0.3; // Darker at night
            ambientColor = new Color(100, 100, 150); // Bluish night ambient
        }
    }
    
    /**
     * Add an additional light source (like lightning)
     * @param position Position of the light
     * @param color Color of the light
     * @param intensity Light intensity
     * @param duration How long the light lasts in milliseconds
     */
    public void addLightSource(Point position, Color color, double intensity, int duration) {
        additionalLights.add(new LightSource(position, color, intensity, duration));
    }
    
    /**
     * Update all light sources (fade out temporary lights)
     */
    public void update() {
        // Update additional light sources
        for (int i = additionalLights.size() - 1; i >= 0; i--) {
            LightSource light = additionalLights.get(i);
            light.update();
            
            if (light.isExpired()) {
                additionalLights.remove(i);
            }
        }
    }
    
    /**
     * Get the lighting factors for a given point
     * @param x X position
     * @param y Y position
     * @param normal Surface normal vector (dx, dy)
     * @param width Panel width
     * @param height Panel height
     * @return Color adjustment factors (r, g, b multipliers)
     */
    public double[] getLightingFactors(int x, int y, Point2D normal, int width, int height) {
        double[] factors = new double[3];
        
        // Start with ambient light
        factors[0] = ambientColor.getRed() / 255.0 * ambientIntensity;
        factors[1] = ambientColor.getGreen() / 255.0 * ambientIntensity;
        factors[2] = ambientColor.getBlue() / 255.0 * ambientIntensity;
        
        // Add sun light if above horizon
        if (sunPosition != null && sunIntensity > 0) {
            // Calculate light direction from point to sun
            double dx = sunPosition.x - x;
            double dy = sunPosition.y - y;
            double distance = Math.sqrt(dx * dx + dy * dy);
            
            if (distance > 0) {
                // Normalize direction vector
                dx /= distance;
                dy /= distance;
                
                // Calculate dot product with normal (for directional lighting)
                double dot = 0;
                if (normal != null) {
                    dot = dx * normal.getX() + dy * normal.getY();
                } else {
                    dot = Math.max(0, -dy); // Default normal points up
                }
                
                // Apply sun color with intensity based on angle
                double intensityFactor = Math.max(0.2, dot) * sunIntensity;
                factors[0] += sunColor.getRed() / 255.0 * intensityFactor;
                factors[1] += sunColor.getGreen() / 255.0 * intensityFactor;
                factors[2] += sunColor.getBlue() / 255.0 * intensityFactor;
            }
        }
        
        // Add contribution from additional lights
        for (LightSource light : additionalLights) {
            if (light.getIntensity() > 0) {
                // Calculate distance from point to light
                double dx = light.getPosition().x - x;
                double dy = light.getPosition().y - y;
                double distance = Math.sqrt(dx * dx + dy * dy);
                
                // Apply inverse square falloff
                double falloff = 300.0 / (distance + 10); // Prevent division by zero
                falloff = Math.min(1.0, falloff); // Cap at 1.0
                
                // Add light contribution
                double lightFactor = falloff * light.getIntensity();
                Color lightColor = light.getColor();
                
                factors[0] += lightColor.getRed() / 255.0 * lightFactor;
                factors[1] += lightColor.getGreen() / 255.0 * lightFactor;
                factors[2] += lightColor.getBlue() / 255.0 * lightFactor;
            }
        }
        
        // Clamp factors to prevent over-brightening
        factors[0] = Math.min(1.5, factors[0]);
        factors[1] = Math.min(1.5, factors[1]);
        factors[2] = Math.min(1.5, factors[2]);
        
        return factors;
    }
    
    /**
     * Apply lighting to a color
     * @param baseColor Original color
     * @param x X position
     * @param y Y position
     * @param normal Surface normal vector
     * @param width Panel width
     * @param height Panel height
     * @return Modified color with lighting applied
     */
    public Color applyLighting(Color baseColor, int x, int y, Point2D normal, int width, int height) {
        // Get lighting factors
        double[] factors = getLightingFactors(x, y, normal, width, height);
        
        // Apply to base color
        int r = (int)(baseColor.getRed() * factors[0]);
        int g = (int)(baseColor.getGreen() * factors[1]);
        int b = (int)(baseColor.getBlue() * factors[2]);
        
        // Clamp values to valid range
        r = Math.min(255, Math.max(0, r));
        g = Math.min(255, Math.max(0, g));
        b = Math.min(255, Math.max(0, b));
        
        return new Color(r, g, b, baseColor.getAlpha());
    }
    
    /**
     * Create a gradient paint with lighting applied
     * @param x1 Start x
     * @param y1 Start y
     * @param c1 Start color
     * @param x2 End x
     * @param y2 End y
     * @param c2 End color
     * @param width Panel width
     * @param height Panel height
     * @return Gradient paint with lighting applied
     */
    public GradientPaint createLitGradient(float x1, float y1, Color c1, 
                                          float x2, float y2, Color c2, 
                                          int width, int height) {
        // Calculate normal vector for this surface
        Point2D normal = new Point2D.Double(y2 - y1, -(x2 - x1));
        
        // Apply lighting to both colors
        Color litColor1 = applyLighting(c1, (int)x1, (int)y1, normal, width, height);
        Color litColor2 = applyLighting(c2, (int)x2, (int)y2, normal, width, height);
        
        return new GradientPaint(x1, y1, litColor1, x2, y2, litColor2);
    }
    
    /**
     * Get sun position
     * @return Sun position or null if sun is below horizon
     */
    public Point getSunPosition() {
        return sunPosition;
    }
    
    /**
     * Set time of day
     * @param hour Hour (0-24)
     */
    public void setTimeOfDay(double hour) {
        this.timeOfDay = hour;
    }
    
    /**
     * Draw sun and light visualization for debug
     * @param g2d Graphics context
     * @param width Panel width
     * @param height Panel height
     */
    public void debugDraw(Graphics2D g2d, int width, int height) {
        // Draw sun if visible
        if (sunPosition != null) {
            int sunSize = 40;
            g2d.setColor(sunColor);
            g2d.fillOval(sunPosition.x - sunSize/2, sunPosition.y - sunSize/2, sunSize, sunSize);
            
            // Draw rays
            g2d.setStroke(new BasicStroke(2.0f));
            for (int i = 0; i < 8; i++) {
                double angle = Math.PI * i / 4.0;
                int rayLength = sunSize / 2 + 10;
                int x1 = sunPosition.x + (int)(Math.cos(angle) * sunSize/2);
                int y1 = sunPosition.y + (int)(Math.sin(angle) * sunSize/2);
                int x2 = sunPosition.x + (int)(Math.cos(angle) * rayLength);
                int y2 = sunPosition.y + (int)(Math.sin(angle) * rayLength);
                g2d.drawLine(x1, y1, x2, y2);
            }
        }
        
        // Draw additional lights
        for (LightSource light : additionalLights) {
            Point pos = light.getPosition();
            int size = (int)(20 * light.getIntensity());
            
            // Create radial gradient for light glow
            RadialGradientPaint paint = new RadialGradientPaint(
                pos.x, pos.y, size, 
                new float[]{0.0f, 0.7f, 1.0f},
                new Color[]{
                    light.getColor(),
                    new Color(light.getColor().getRed(), 
                             light.getColor().getGreen(),
                             light.getColor().getBlue(), 100),
                    new Color(0, 0, 0, 0)
                }
            );
            
            g2d.setPaint(paint);
            g2d.fillOval(pos.x - size, pos.y - size, size * 2, size * 2);
        }
    }
    
    /**
     * Class representing a temporary light source
     */
    private class LightSource {
        private Point position;
        private Color color;
        private double intensity;
        private long startTime;
        private int duration;
        
        /**
         * Create a new light source
         * @param position Position
         * @param color Color
         * @param intensity Intensity (0-1)
         * @param duration Duration in milliseconds
         */
        public LightSource(Point position, Color color, double intensity, int duration) {
            this.position = position;
            this.color = color;
            this.intensity = intensity;
            this.duration = duration;
            this.startTime = System.currentTimeMillis();
        }
        
        /**
         * Update light (fade out over time)
         */
        public void update() {
            long elapsed = System.currentTimeMillis() - startTime;
            
            if (elapsed > duration) {
                intensity = 0;
            } else {
                // Linear fade out over duration
                intensity *= 1.0 - ((double)elapsed / duration);
            }
        }
        
        /**
         * Check if light has expired
         * @return True if light should be removed
         */
        public boolean isExpired() {
            return System.currentTimeMillis() - startTime > duration;
        }
        
        /**
         * Get light position
         * @return Light position
         */
        public Point getPosition() {
            return position;
        }
        
        /**
         * Get light color
         * @return Light color
         */
        public Color getColor() {
            return color;
        }
        
        /**
         * Get current intensity
         * @return Intensity (0-1)
         */
        public double getIntensity() {
            return intensity;
        }
    }
}
