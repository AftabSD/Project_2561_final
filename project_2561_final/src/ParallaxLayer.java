/*
 * Copyright (C) 2025 Shivaji Patil, College of the North Atlantic
 * All rights reserved.
 * 
 * Aircraft Simulation Project
 */

import java.awt.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.Random;

/**
 * Represents a single layer in a parallax scrolling background
 * Each layer moves at a different speed to create depth illusion
 */
public class ParallaxLayer {
    private double scrollSpeed;
    private double offsetX = 0;
    private Color baseColor;
    private int yPosition; // y position in screen coordinates
    private ArrayList<Shape> shapes = new ArrayList<>();
    private double opacity;
    private boolean hasRandomHeight;
    private int minHeight, maxHeight;
    private int frequency; // How many shapes per screen width
    private static Random random = new Random();
    private boolean isForeground;
    private boolean castShadows;
    private Color shadowColor;
    
    // For mountains/terrain
    private int[] heightMap;
    private GradientPaint gradientPaint;
    
    /**
     * Create a new parallax layer with shapes
     * @param scrollSpeed Speed at which this layer scrolls (lower = farther away)
     * @param baseColor Base color of this layer
     * @param yPosition Y position from top of screen
     * @param opacity Opacity of this layer
     * @param hasRandomHeight Whether shapes have random heights
     * @param minHeight Minimum shape height
     * @param maxHeight Maximum shape height
     * @param frequency How many shapes per screen width
     * @param isForeground Whether this is a foreground layer (in front of aircraft)
     * @param castShadows Whether this layer casts shadows
     */
    public ParallaxLayer(double scrollSpeed, Color baseColor, int yPosition, 
                        double opacity, boolean hasRandomHeight,
                        int minHeight, int maxHeight, int frequency, 
                        boolean isForeground, boolean castShadows) {
        this.scrollSpeed = scrollSpeed;
        this.baseColor = baseColor;
        this.yPosition = yPosition;
        this.opacity = opacity;
        this.hasRandomHeight = hasRandomHeight;
        this.minHeight = minHeight;
        this.maxHeight = maxHeight;
        this.frequency = frequency;
        this.isForeground = isForeground;
        this.castShadows = castShadows;
        
        if (castShadows) {
            // Create a semi-transparent shadow color
            this.shadowColor = new Color(0, 0, 0, 80);
        }
    }
    
    /**
     * Initialize layer with terrain heightmap
     * @param width Width of the panel
     */
    public void initializeTerrainLayer(int width) {
        // Create a height map for a continuous mountain range
        heightMap = new int[width * 3]; // 3x screen width for seamless scrolling
        
        // Start with some random heights
        for (int i = 0; i < heightMap.length; i += 20) {
            heightMap[i] = random.nextInt(maxHeight - minHeight) + minHeight;
        }
        
        // Interpolate between points for smooth mountains
        for (int i = 0; i < heightMap.length; i++) {
            if (i % 20 != 0) { // If not directly set
                int prev = i - (i % 20);
                int next = Math.min(prev + 20, heightMap.length - 1);
                if (next == prev) {
                    heightMap[i] = heightMap[prev];
                } else {
                    float ratio = (i - prev) / 20.0f;
                    heightMap[i] = (int)(heightMap[prev] * (1 - ratio) + heightMap[next] * ratio);
                }
            }
        }
        
        // Add some small variation
        for (int i = 0; i < heightMap.length; i++) {
            heightMap[i] += random.nextInt(21) - 10; // +/- 10 pixels
        }
    }
    
    /**
     * Initialize layer with individual shapes
     * @param width Width of the panel
     */
    public void initializeShapeLayer(int width) {
        // Clear any existing shapes
        shapes.clear();
        
        // Calculate width of each shape based on frequency
        int shapeWidth = width / frequency;
        
        // Create shapes across 3x the screen width for seamless scrolling
        for (int i = 0; i < frequency * 3; i++) {
            int height = hasRandomHeight ? 
                random.nextInt(maxHeight - minHeight) + minHeight : 
                (maxHeight + minHeight) / 2;
            
            int x = i * shapeWidth;
            
            // Create different shape types depending on the layer
            if (baseColor.getRed() > 200 && baseColor.getGreen() > 200) {
                // Cloud-like shapes
                createCloudShape(x, height, shapeWidth);
            } else if (baseColor.getRed() > 100 && baseColor.getGreen() < 100) {
                // Mountain-like shapes
                createMountainShape(x, height, shapeWidth);
            } else {
                // Default shape (rectangle)
                shapes.add(new Rectangle2D.Double(x, yPosition, shapeWidth, height));
            }
        }
    }
    
    private void createCloudShape(int x, int height, int width) {
        // Create a cloud-like shape with multiple overlapping ellipses
        int cloudHeight = height / 2;
        int numPuffs = width / 20 + 1;
        
        for (int i = 0; i < numPuffs; i++) {
            int puffX = x + (i * width/numPuffs);
            int puffSize = cloudHeight + random.nextInt(cloudHeight);
            shapes.add(new Ellipse2D.Double(
                puffX - puffSize/4, 
                yPosition - random.nextInt(cloudHeight/2), 
                puffSize, puffSize));
        }
    }
    
    private void createMountainShape(int x, int height, int width) {
        // Create a mountain-like triangular shape
        int[] xPoints = {x, x + width/2, x + width};
        int[] yPoints = {yPosition, yPosition - height, yPosition};
        
        shapes.add(new Polygon(xPoints, yPoints, 3));
    }
    
    /**
     * Update layer position based on movement
     * @param baseSpeed Base scrolling speed
     */
    public void update(double baseSpeed) {
        offsetX -= baseSpeed * scrollSpeed;
        
        // Reset offset when it scrolls by one screen width
        // This creates the illusion of infinite scrolling
        if (offsetX < -2000) {
            offsetX += 2000;
        }
    }
    
    /**
     * Draw terrain layer using height map
     * @param g2d Graphics context
     * @param width Panel width
     * @param height Panel height
     * @param sunPosition Sun position for lighting
     */
    public void drawTerrainLayer(Graphics2D g2d, int width, int height, Point sunPosition) {
        if (heightMap == null) {
            initializeTerrainLayer(width);
        }
        
        // Calculate the starting index in the heightMap based on scrolling
        int startIdx = (int)(-offsetX) % heightMap.length;
        if (startIdx < 0) startIdx += heightMap.length;
        
        // Calculate light direction from sun
        double sunAngle = 0;
        if (sunPosition != null) {
            sunAngle = Math.atan2(height - sunPosition.y, width/2 - sunPosition.x);
        }
        
        // Calculate light factor based on sun angle
        double lightFactor = Math.max(0.3, Math.abs(Math.sin(sunAngle)));
        
        // Create or update gradient paint for this terrain
        int r = baseColor.getRed();
        int g = baseColor.getGreen();
        int b = baseColor.getBlue();
        
        // Calculate lighter and darker variants for gradient
        Color lightColor = new Color(
            Math.min(255, (int)(r * 1.2)), 
            Math.min(255, (int)(g * 1.2)), 
            Math.min(255, (int)(b * 1.2)),
            (int)(opacity * 255)
        );
        
        Color darkColor = new Color(
            (int)(r * 0.7), 
            (int)(g * 0.7), 
            (int)(b * 0.7),
            (int)(opacity * 255)
        );
        
        // Create polygon for this terrain section
        int[] xPoints = new int[width + 2];
        int[] yPoints = new int[width + 2];
        
        // Add points along the terrain
        for (int x = 0; x < width; x++) {
            int mapIdx = (startIdx + x) % heightMap.length;
            xPoints[x] = x;
            yPoints[x] = yPosition - heightMap[mapIdx];
        }
        
        // Close the polygon at the bottom
        xPoints[width] = width;
        yPoints[width] = height;
        xPoints[width+1] = 0;
        yPoints[width+1] = height;
        
        // Draw with gradient based on sun position
        GradientPaint gradient = new GradientPaint(
            0, yPosition - maxHeight, lightColor,
            0, yPosition, darkColor
        );
        
        g2d.setPaint(gradient);
        g2d.fillPolygon(xPoints, yPoints, width + 2);
        
        // Draw outline
        g2d.setColor(new Color(0, 0, 0, 60));
        g2d.setStroke(new BasicStroke(2.0f));
        
        // Only draw the terrain outline, not the bottom closing lines
        for (int x = 0; x < width-1; x++) {
            g2d.drawLine(xPoints[x], yPoints[x], xPoints[x+1], yPoints[x+1]);
        }
        
        // Draw shadow if needed
        if (castShadows && sunPosition != null) {
            drawTerrainShadow(g2d, width, height, xPoints, yPoints, sunPosition);
        }
    }
    
    private void drawTerrainShadow(Graphics2D g2d, int width, int height, 
                                  int[] terrainX, int[] terrainY, Point sunPosition) {
        // Calculate shadow projection
        int shadowDistance = 30; // How far shadows extend
        int sunX = sunPosition.x;
        
        // Shadow polygon points
        int[] shadowX = new int[width];
        int[] shadowY = new int[width];
        
        // Create shadow points by projecting terrain points away from sun
        for (int x = 0; x < width; x++) {
            // Calculate vector from sun to this point
            int dx = x - sunX;
            
            // Project shadow based on distance from sun
            shadowX[x] = x + (dx > 0 ? shadowDistance : -shadowDistance);
            shadowY[x] = terrainY[x] + shadowDistance;
        }
        
        // Draw shadow with alpha composite
        Composite originalComposite = g2d.getComposite();
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.4f));
        g2d.setColor(shadowColor);
        
        // Draw shadow as lines from terrain to shadow points
        for (int x = 0; x < width-1; x++) {
            if (terrainY[x] < height - 5) { // Only if point is above ground
                int x1 = terrainX[x];
                int y1 = terrainY[x];
                int x2 = shadowX[x];
                int y2 = shadowY[x];
                
                if (y2 < height) {
                    g2d.drawLine(x1, y1, x2, y2);
                }
            }
        }
        
        g2d.setComposite(originalComposite);
    }
    
    /**
     * Draw shape layer with proper perspective and lighting
     * @param g2d Graphics context
     * @param width Panel width
     * @param height Panel height
     * @param sunPosition Sun position for lighting
     * @param aircraftY Aircraft vertical position for shadow casting
     */
    public void drawShapeLayer(Graphics2D g2d, int width, int height, Point sunPosition, int aircraftY) {
        if (shapes.isEmpty()) {
            initializeShapeLayer(width);
        }
        
        // Apply transparency
        Composite originalComposite = g2d.getComposite();
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float)opacity));
        
        // Save original transform
        AffineTransform originalTransform = g2d.getTransform();
        
        // Calculate shadow angle based on sun position if available
        double shadowAngle = Math.PI / 4; // Default 45 degrees
        double shadowLength = 20;
        
        if (sunPosition != null) {
            shadowAngle = Math.atan2(height - sunPosition.y, width/2 - sunPosition.x);
            shadowLength = 30 + 20 * Math.abs(Math.sin(shadowAngle));
        }
        
        // Draw each shape with appropriate transform and shading
        for (Shape shape : shapes) {
            Rectangle bounds = shape.getBounds();
            
            // Apply parallax scrolling offset
            AffineTransform transform = new AffineTransform();
            transform.translate(offsetX, 0);
            
            // Only draw if visible
            if (bounds.x + bounds.width + offsetX >= 0 && 
                bounds.x + offsetX <= width) {
                
                // Calculate perspective scale based on y position
                double perspectiveScale = 1.0;
                if (!isForeground) {
                    // Background objects get smaller with height (farther away)
                    perspectiveScale = 0.7 + (double)(bounds.y) / height * 0.3;
                } else {
                    // Foreground objects get larger with height (closer to viewer)
                    perspectiveScale = 1.0 + (double)(height - bounds.y) / height * 0.2;
                }
                
                // Apply scaling from perspective
                transform.translate(bounds.x, bounds.y);
                transform.scale(perspectiveScale, perspectiveScale);
                transform.translate(-bounds.x, -bounds.y);
                
                // Apply transform and draw shape
                g2d.setTransform(transform);
                
                // Choose appropriate drawing method based on shape type
                if (shape instanceof Ellipse2D) {
                    // It's a cloud
                    drawCloudWithLighting(g2d, (Ellipse2D)shape, sunPosition);
                } else if (shape instanceof Polygon) {
                    // It's a mountain
                    drawMountainWithLighting(g2d, (Polygon)shape, sunPosition);
                } else {
                    // Default shape drawing
                    g2d.setColor(baseColor);
                    g2d.fill(shape);
                    g2d.setColor(Color.BLACK);
                    g2d.draw(shape);
                }
                
                // Draw shadow if needed
                if (castShadows) {
                    drawShadow(g2d, shape, shadowAngle, shadowLength, aircraftY);
                }
            }
        }
        
        // Restore original graphics state
        g2d.setTransform(originalTransform);
        g2d.setComposite(originalComposite);
    }
    
    private void drawCloudWithLighting(Graphics2D g2d, Ellipse2D cloud, Point sunPosition) {
        Rectangle bounds = cloud.getBounds();
        
        // Create gradient based on sun position
        Color brightColor = new Color(255, 255, 255, (int)(255 * opacity));
        Color dimColor = new Color(180, 180, 200, (int)(255 * opacity));
        
        // Default top-to-bottom gradient if no sun
        float x1 = bounds.x;
        float y1 = bounds.y;
        float x2 = bounds.x;
        float y2 = bounds.y + bounds.height;
        
        // Adjust gradient based on sun position if available
        if (sunPosition != null) {
            // Calculate vector from cloud center to sun
            int centerX = bounds.x + bounds.width/2;
            int centerY = bounds.y + bounds.height/2;
            
            // Unit vector in sun direction
            double dx = sunPosition.x - centerX;
            double dy = sunPosition.y - centerY;
            double length = Math.sqrt(dx*dx + dy*dy);
            
            if (length > 0) {
                dx /= length;
                dy /= length;
                
                // Create gradient from dark to light across cloud
                x1 = (float)(centerX - dx * bounds.width/2);
                y1 = (float)(centerY - dy * bounds.height/2);
                x2 = (float)(centerX + dx * bounds.width/2);
                y2 = (float)(centerY + dy * bounds.height/2);
            }
        }
        
        // Draw cloud with gradient
        GradientPaint gradient = new GradientPaint(x1, y1, dimColor, x2, y2, brightColor);
        g2d.setPaint(gradient);
        g2d.fill(cloud);
        
        // Add subtle outline
        g2d.setColor(new Color(200, 200, 220, (int)(100 * opacity)));
        g2d.draw(cloud);
    }
    
    private void drawMountainWithLighting(Graphics2D g2d, Polygon mountain, Point sunPosition) {
        Rectangle bounds = mountain.getBounds();
        
        // Default mountain coloring
        Color topColor = new Color(
            Math.min(255, baseColor.getRed() + 30),
            Math.min(255, baseColor.getGreen() + 30),
            Math.min(255, baseColor.getBlue() + 30),
            (int)(255 * opacity)
        );
        
        Color bottomColor = new Color(
            Math.max(0, baseColor.getRed() - 40),
            Math.max(0, baseColor.getGreen() - 40),
            Math.max(0, baseColor.getBlue() - 40),
            (int)(255 * opacity)
        );
        
        // Create gradient for mountain
        GradientPaint gradient = new GradientPaint(
            bounds.x, bounds.y, topColor,
            bounds.x, bounds.y + bounds.height, bottomColor
        );
        
        g2d.setPaint(gradient);
        g2d.fill(mountain);
        
        // Add outline
        g2d.setColor(new Color(0, 0, 0, (int)(80 * opacity)));
        g2d.draw(mountain);
    }
    
    private void drawShadow(Graphics2D g2d, Shape shape, double shadowAngle, double shadowLength, int aircraftY) {
        Rectangle bounds = shape.getBounds();
        
        // Only cast shadows on shapes below the aircraft
        if (bounds.y < aircraftY) {
            return;
        }
        
        // Create shadow transform
        AffineTransform shadowTransform = new AffineTransform();
        
        // Translate to shape position
        shadowTransform.translate(bounds.x, bounds.y);
        
        // Scale and shear for shadow
        shadowTransform.shear(Math.cos(shadowAngle) * 0.5, 0);
        
        // Apply shadow offset
        shadowTransform.translate(
            Math.cos(shadowAngle) * shadowLength,
            Math.sin(shadowAngle) * shadowLength
        );
        
        // Transform back
        shadowTransform.translate(-bounds.x, -bounds.y);
        
        // Create shadow shape
        Shape shadowShape = shadowTransform.createTransformedShape(shape);
        
        // Draw shadow with alpha
        Composite originalComposite = g2d.getComposite();
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.3f));
        g2d.setColor(shadowColor);
        g2d.fill(shadowShape);
        g2d.setComposite(originalComposite);
    }
    
    /**
     * Draw this layer
     * @param g2d Graphics context
     * @param width Panel width
     * @param height Panel height
     * @param sunPosition Position of the sun for lighting
     * @param aircraftY Aircraft vertical position for shadow casting
     */
    public void draw(Graphics2D g2d, int width, int height, Point sunPosition, int aircraftY) {
        if (heightMap != null) {
            drawTerrainLayer(g2d, width, height, sunPosition);
        } else {
            drawShapeLayer(g2d, width, height, sunPosition, aircraftY);
        }
    }
    
    /**
     * @return Whether this layer is in the foreground
     */
    public boolean isForeground() {
        return isForeground;
    }
}
