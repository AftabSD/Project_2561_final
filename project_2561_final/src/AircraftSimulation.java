import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.Random;
import java.util.ArrayList;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * A simplified version of the Aircraft Simulation with all the features we added
 * including thunderstorm avoidance, day/night cycle, and altitude display
 */
public class AircraftSimulation extends JPanel implements ActionListener {
    // Constants
    private static final int PANEL_WIDTH = 1024;
    private static final int PANEL_HEIGHT = 768;
    private static final int AIRCRAFT_SIZE = 100;
    
    // State variables
    private double currentAltitude = 10000.0;
    private double targetAltitude = 10000.0;
    private double thunderstormCloudHeight = 35000.0;
    private boolean hasThunderstorm = false;
    private boolean isClimbingDecision = false;
    private String currentDecision = "Cruising at altitude";
    private double turbulenceFactor = 0.0;
    private double thunderstormSpan = 15.0; // in km
    private boolean isDayTime = true;
    private double sunPosition = 0.5;  // 0=dawn, 0.5=noon, 1.0=dusk, 1.5=midnight
    private double backgroundOffset = 0;
    private double flightSpeed = 300;  // knots
    
    // Animation timer
    private Timer timer;
    private Random random = new Random();
    
    // Thunderstorm detection
    private boolean thunderstormAhead = false;
    private double timeOfDay = 0.5; // 0=dawn, 0.5=noon, 1.0=dusk, 1.5=midnight
    private int dayNightCycleCounter = 0;
    
    // List of clouds and obstacles
    private ArrayList<Cloud> clouds = new ArrayList<>();
    private ArrayList<Obstacle> obstacles = new ArrayList<>();
    
    public AircraftSimulation() {
        setPreferredSize(new Dimension(PANEL_WIDTH, PANEL_HEIGHT));
        setBackground(Color.BLACK);
        
        // Initialize clouds and obstacles
        for (int i = 0; i < 10; i++) {
            clouds.add(new Cloud(
                random.nextInt(PANEL_WIDTH), 
                random.nextInt(PANEL_HEIGHT / 3), 
                20 + random.nextInt(40)
            ));
        }
        
        // Add a thunderstorm
        obstacles.add(new Obstacle(
            PANEL_WIDTH + 200, 
            PANEL_HEIGHT / 3, 
            100,
            1 // type 1 = thunderstorm
        ));
        
        // Start the animation timer
        timer = new Timer(33, this);
        timer.start();
    }
    
    @Override
    public void actionPerformed(ActionEvent e) {
        // Process day/night cycle
        dayNightCycleCounter++;
        if (dayNightCycleCounter > 300) {
            dayNightCycleCounter = 0;
            timeOfDay += 0.1;
            if (timeOfDay > 2.0) timeOfDay = 0;
            sunPosition = timeOfDay;
            isDayTime = timeOfDay < 1.0 || timeOfDay > 1.8;
        }
        
        // Update aircraft altitude
        if (Math.abs(currentAltitude - targetAltitude) > 50) {
            double direction = targetAltitude > currentAltitude ? 1 : -1;
            currentAltitude += direction * 150; // climb/descend rate in ft/min converted to update rate
        }
        
        // Process obstacles
        processObstacles();
        
        // Update turbulence
        turbulenceFactor = (random.nextDouble() - 0.5) * 10;
        
        // Scroll background
        backgroundOffset += flightSpeed / 30.0;
        
        // Update cloud positions
        for (Cloud cloud : clouds) {
            cloud.x -= flightSpeed / 30.0;
            if (cloud.x < -100) {
                cloud.x = PANEL_WIDTH + random.nextInt(200);
                cloud.y = random.nextInt(PANEL_HEIGHT / 3);
            }
        }
        
        repaint();
    }
    
    private void processObstacles() {
        hasThunderstorm = false;
        thunderstormAhead = false;
        
        for (int i = 0; i < obstacles.size(); i++) {
            Obstacle obstacle = obstacles.get(i);
            obstacle.x -= flightSpeed / 30.0;
            
            if (obstacle.type == 1) { // Thunderstorm
                hasThunderstorm = true;
                double stormSeverity = (obstacle.size - 60) / 40.0;
                thunderstormCloudHeight = 28000 + (stormSeverity * 17000);
                
                if (obstacle.x > PANEL_WIDTH / 4 - obstacle.size && 
                    obstacle.x < PANEL_WIDTH / 4 + PANEL_WIDTH/2) {
                    thunderstormAhead = true;
                    isClimbingDecision = true;
                    targetAltitude = thunderstormCloudHeight + 3000;
                    currentDecision = "Climbing to avoid thunderstorm";
                }
            }
            
            // Remove obstacles that have moved off screen
            if (obstacle.x < -200) {
                obstacles.remove(i);
                i--;
                
                // Generate new obstacles
                if (random.nextDouble() < 0.3) {
                    obstacles.add(new Obstacle(
                        PANEL_WIDTH + 200 + random.nextInt(500), 
                        PANEL_HEIGHT / 3, 
                        60 + random.nextInt(40),
                        1 // type 1 = thunderstorm
                    ));
                }
            }
        }
        
        // If no thunderstorms are ahead and we're climbing for one, return to cruising altitude
        if (!thunderstormAhead && isClimbingDecision && currentAltitude > 15000) {
            targetAltitude = 10000;
            isClimbingDecision = false;
            currentDecision = "Returning to cruising altitude";
        }
    }
    
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        
        // Enable antialiasing
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        // Draw sky based on time of day
        drawSky(g2d);
        
        // Draw celestial body (sun or moon)
        drawCelestialBody(g2d);
        
        // If night time, draw stars
        if (timeOfDay >= 1.0 && timeOfDay <= 1.8) {
            drawStars(g2d);
        }
        
        // Draw clouds
        for (Cloud cloud : clouds) {
            cloud.draw(g2d);
        }
        
        // Draw obstacles (thunderstorms)
        for (Obstacle obstacle : obstacles) {
            obstacle.draw(g2d);
        }
        
        // Draw ground
        drawGround(g2d);
        
        // Draw the aircraft
        drawAircraft(g2d, PANEL_WIDTH / 4, PANEL_HEIGHT / 2);
        
        // Draw weather and time information
        drawWeatherAndTimeInfo(g2d);
        
        // Draw altitude and decision information
        drawDecisionAndAltitudeInfo(g2d);
    }
    
    private void drawSky(Graphics2D g2d) {
        Color topColor, bottomColor;
        
        if (timeOfDay < 0.2) { // Dawn
            topColor = new Color(70, 70, 100);
            bottomColor = new Color(255, 140, 40);
        } else if (timeOfDay < 1.0) { // Day
            topColor = new Color(100, 150, 255);
            bottomColor = new Color(135, 206, 235);
        } else if (timeOfDay < 1.2) { // Dusk
            topColor = new Color(70, 70, 100);
            bottomColor = new Color(255, 140, 40);
        } else { // Night
            topColor = new Color(10, 10, 40);
            bottomColor = new Color(20, 20, 60);
        }
        
        // Darken sky if there's a thunderstorm
        if (hasThunderstorm) {
            topColor = blendColors(topColor, new Color(20, 20, 30), 0.4);
            bottomColor = blendColors(bottomColor, new Color(40, 40, 60), 0.4);
        }
        
        GradientPaint skyGradient = new GradientPaint(
            0, 0, topColor,
            0, getHeight(), bottomColor
        );
        
        g2d.setPaint(skyGradient);
        g2d.fillRect(0, 0, getWidth(), getHeight());
    }
    
    private Color blendColors(Color c1, Color c2, double ratio) {
        int r = (int)(c1.getRed() * (1-ratio) + c2.getRed() * ratio);
        int g = (int)(c1.getGreen() * (1-ratio) + c2.getGreen() * ratio);
        int b = (int)(c1.getBlue() * (1-ratio) + c2.getBlue() * ratio);
        return new Color(r, g, b);
    }
    
    private void drawCelestialBody(Graphics2D g2d) {
        int celestialSize = 60;
        int celestialX;
        int celestialY;
        
        // Calculate position based on time of day
        double angle = Math.PI * timeOfDay;
        celestialX = (int)(getWidth() * 0.5);
        celestialY = (int)(getHeight() * 0.5 - Math.sin(angle) * getHeight() * 0.4);
        
        if (sunPosition < 1.0) { // Draw sun
            GradientPaint sunGradient = new GradientPaint(
                celestialX - celestialSize/2, celestialY - celestialSize/2, Color.YELLOW,
                celestialX + celestialSize/2, celestialY + celestialSize/2, new Color(255, 200, 50)
            );
            g2d.setPaint(sunGradient);
            g2d.fillOval(celestialX - celestialSize/2, celestialY - celestialSize/2, 
                      celestialSize, celestialSize);
            
            // Draw sun rays
            g2d.setColor(new Color(255, 255, 100, 150));
            g2d.setStroke(new BasicStroke(2.0f));
            for (int i = 0; i < 12; i++) {
                double rayAngle = i * Math.PI / 6;
                int innerX = (int)(celestialX + Math.cos(rayAngle) * celestialSize/2);
                int innerY = (int)(celestialY + Math.sin(rayAngle) * celestialSize/2);
                int outerX = (int)(celestialX + Math.cos(rayAngle) * celestialSize);
                int outerY = (int)(celestialY + Math.sin(rayAngle) * celestialSize);
                g2d.drawLine(innerX, innerY, outerX, outerY);
            }
        } else { // Draw moon
            g2d.setColor(Color.LIGHT_GRAY);
            g2d.fillOval(celestialX - celestialSize/2, celestialY - celestialSize/2, 
                      celestialSize, celestialSize);
            
            // Draw craters
            g2d.setColor(new Color(180, 180, 210));
            for (int i = 0; i < 6; i++) {
                int craterSize = 5 + random.nextInt(10);
                int craterX = celestialX - celestialSize/4 + random.nextInt(celestialSize/2);
                int craterY = celestialY - celestialSize/4 + random.nextInt(celestialSize/2);
                g2d.fillOval(craterX - craterSize/2, craterY - craterSize/2, craterSize, craterSize);
            }
        }
    }
    
    private void drawStars(Graphics2D g2d) {
        g2d.setColor(Color.WHITE);
        for (int i = 0; i < 200; i++) {
            int starX = random.nextInt(getWidth());
            int starY = random.nextInt(getHeight() * 2/3);
            int starSize = 1 + random.nextInt(2);
            
            // Make some stars twinkle
            if (i % 5 == 0 && System.currentTimeMillis() % 1000 < 500) {
                g2d.setColor(new Color(255, 255, 200));
                starSize += 1;
            } else {
                g2d.setColor(Color.WHITE);
            }
            
            g2d.fillOval(starX, starY, starSize, starSize);
        }
    }
    
    private void drawGround(Graphics2D g2d) {
        int width = getWidth();
        int height = getHeight();
        int groundY = (int)(height * 0.7); // Ground starts at 70% of screen height
        
        // Draw the main ground area with gradient
        GradientPaint groundGradient = new GradientPaint(
            0, groundY, new Color(60, 130, 30), // Darker green at top
            0, height, new Color(20, 80, 20)    // Darker green at bottom
        );
        
        g2d.setPaint(groundGradient);
        g2d.fillRect(0, groundY, width, height - groundY);
        
        // Add scrolling effect to ground features
        double scrollOffset = backgroundOffset % width;
        
        // Draw distant mountains (simplified)
        g2d.setColor(new Color(40, 70, 40));
        Path2D.Double mountains = new Path2D.Double();
        mountains.moveTo(-20, groundY);
        
        for (int x = -20; x < width + 20; x += 20) {
            double height2 = 20 + Math.sin(x / 100.0) * 20;
            height2 += Math.sin((x + scrollOffset * 0.7) / 30.0) * 5; // Add small variations
            mountains.lineTo(x, groundY - height2);
        }
        
        mountains.lineTo(width + 20, groundY);
        mountains.closePath();
        g2d.fill(mountains);
    }
    
    private void drawAircraft(Graphics2D g2d, int x, int y) {
        // Save the original transform
        AffineTransform originalTransform = g2d.getTransform();
        
        // Apply turbulence factor to aircraft position
        y += turbulenceFactor;
        
        // Prevent aircraft from going below ground level
        int groundY = getHeight() - getHeight()/3;
        if (y >= groundY - AIRCRAFT_SIZE/2) {
            y = groundY - AIRCRAFT_SIZE/2;
        }
        
        // Draw jumbo jet fuselage
        g2d.setColor(Color.LIGHT_GRAY);
        g2d.fillRoundRect(x - AIRCRAFT_SIZE, y - AIRCRAFT_SIZE/4, 
                        AIRCRAFT_SIZE*2, AIRCRAFT_SIZE/2, 
                        AIRCRAFT_SIZE/3, AIRCRAFT_SIZE/3);
        
        // Wings
        g2d.setColor(Color.WHITE);
        g2d.fillRect(x - AIRCRAFT_SIZE/3, y - AIRCRAFT_SIZE/8, 
                    AIRCRAFT_SIZE, AIRCRAFT_SIZE/4);
        
        // Tail
        g2d.setColor(Color.LIGHT_GRAY);
        int[] xTail = {x + AIRCRAFT_SIZE*3/4, x + AIRCRAFT_SIZE, x + AIRCRAFT_SIZE*3/4};
        int[] yTail = {y - AIRCRAFT_SIZE/4, y - AIRCRAFT_SIZE/2, y};
        g2d.fillPolygon(xTail, yTail, 3);
        
        // Cockpit windows
        g2d.setColor(new Color(100, 200, 255));
        g2d.fillRoundRect(x + AIRCRAFT_SIZE/2, y - AIRCRAFT_SIZE/8, 
                        AIRCRAFT_SIZE/4, AIRCRAFT_SIZE/8, 
                        AIRCRAFT_SIZE/16, AIRCRAFT_SIZE/16);
        
        // Navigation lights
        if (System.currentTimeMillis() % 1000 < 500) {
            // Red light on left wingtip
            g2d.setColor(Color.RED);
            g2d.fillOval(x - AIRCRAFT_SIZE/3, y, AIRCRAFT_SIZE/10, AIRCRAFT_SIZE/10);
            
            // Green light on right wingtip
            g2d.setColor(Color.GREEN);
            g2d.fillOval(x + AIRCRAFT_SIZE/3, y, AIRCRAFT_SIZE/10, AIRCRAFT_SIZE/10);
        }
        
        // Restore original transform
        g2d.setTransform(originalTransform);
        
        // Add "YOUR JUMBO JET" label above the aircraft
        g2d.setFont(new Font("Arial", Font.BOLD, 16));
        g2d.setColor(Color.WHITE);
        g2d.drawString("YOUR JUMBO JET", x - 65, y - AIRCRAFT_SIZE/2 - 15);
    }
    
    private String getTimeOfDayText() {
        if (timeOfDay < 0.2) return "Dawn";
        else if (timeOfDay < 1.0) return "Day";
        else if (timeOfDay < 1.2) return "Dusk";
        else return "Night";
    }
    
    private void drawWeatherAndTimeInfo(Graphics2D g2d) {
        // Create semi-transparent background for info display
        g2d.setColor(new Color(0, 0, 0, 180));
        g2d.fillRoundRect(10, 10, 330, 100, 10, 10);
        
        // Display weather information
        g2d.setFont(new Font("Arial", Font.BOLD, 14));
        
        if (hasThunderstorm) {
            g2d.setColor(Color.WHITE);
            g2d.drawString("Time: " + getTimeOfDayText(), 20, 30);
            g2d.drawString("Weather: Thunderstorm - Span: " + String.format("%.1f", thunderstormSpan) + " km", 20, 50);
            g2d.drawString("Storm Height: " + String.format("%.1f", thunderstormCloudHeight) + " ft", 20, 70);
            
            if (currentAltitude > thunderstormCloudHeight) {
                g2d.setColor(Color.GREEN);
                g2d.drawString("SAFE - Above storm by " + String.format("%.1f", (currentAltitude - thunderstormCloudHeight)) + " ft", 20, 90);
            } else {
                g2d.setColor(Color.RED);
                g2d.drawString("WARNING - Below storm by " + String.format("%.1f", (thunderstormCloudHeight - currentAltitude)) + " ft", 20, 90);
            }
        } else {
            g2d.setColor(Color.WHITE);
            g2d.drawString("Time: " + getTimeOfDayText(), 20, 30);
            g2d.drawString("Weather: " + (isDayTime ? "Clear skies" : "Clear night"), 20, 50);
            g2d.drawString("Aircraft Altitude: " + String.format("%.1f", currentAltitude) + " ft", 20, 70);
        }
    }
    
    private void drawDecisionAndAltitudeInfo(Graphics2D g2d) {
        Font largeFont = new Font("Arial", Font.BOLD, 16);
        g2d.setFont(largeFont);
        FontMetrics fm = g2d.getFontMetrics();
        
        // Create altitude display
        String altitudeText = "Altitude: " + String.format("%.1f", currentAltitude) + " ft";
        int textWidth = fm.stringWidth(altitudeText);
        int textHeight = fm.getHeight();
        
        // Background for altitude
        g2d.setColor(new Color(0, 0, 0, 180));
        g2d.fillRoundRect(10, getHeight() - 110, textWidth + 20, textHeight + 10, 10, 10);
        
        // Altitude text
        g2d.setColor(Color.CYAN);
        g2d.drawString(altitudeText, 20, getHeight() - 95);
        
        // Create decision display
        String decisionText = "Decision: " + currentDecision;
        textWidth = fm.stringWidth(decisionText);
        
        // Background for decision
        g2d.setColor(new Color(0, 0, 0, 180));
        g2d.fillRoundRect(10, getHeight() - 80, textWidth + 20, textHeight + 10, 10, 10);
        
        // Decision text with color based on type
        if (currentDecision.contains("Climbing")) {
            g2d.setColor(Color.GREEN);
        } else if (currentDecision.contains("Descending")) {
            g2d.setColor(Color.YELLOW);
        } else if (currentDecision.contains("Returning") || currentDecision.contains("Adjusting")) {
            g2d.setColor(Color.ORANGE);
        } else {
            g2d.setColor(Color.WHITE);
        }
        
        g2d.drawString(decisionText, 20, getHeight() - 65);
        
        // Show target altitude if different from current
        if (Math.abs(targetAltitude - currentAltitude) > 50) {
            String targetText = "Target: " + String.format("%.1f", targetAltitude) + " ft";
            
            // Background for target
            textWidth = fm.stringWidth(targetText);
            g2d.setColor(new Color(0, 0, 0, 180));
            g2d.fillRoundRect(10, getHeight() - 50, textWidth + 20, textHeight + 10, 10, 10);
            
            // Target text
            g2d.setColor(Color.BLUE);
            g2d.drawString(targetText, 20, getHeight() - 35);
        }
    }
    
    // Cloud class for drawing cloud objects
    private class Cloud {
        int x, y, size;
        
        public Cloud(int x, int y, int size) {
            this.x = x;
            this.y = y;
            this.size = size;
        }
        
        public void draw(Graphics2D g2d) {
            Color cloudColor = isDayTime ? 
                new Color(240, 240, 250) : 
                new Color(100, 100, 120);
                
            g2d.setColor(cloudColor);
            g2d.fillOval(x, y, size, size/2);
            g2d.fillOval(x + size/4, y - size/4, size/2, size/2);
            g2d.fillOval(x - size/4, y - size/6, size/2, size/3);
        }
    }
    
    // Obstacle class for drawing obstacles like thunderstorms
    private class Obstacle {
        int x, y, size, type;
        
        public Obstacle(int x, int y, int size, int type) {
            this.x = x;
            this.y = y;
            this.size = size;
            this.type = type; // 1 = thunderstorm
        }
        
        public void draw(Graphics2D g2d) {
            if (type == 1) {
                drawStormCloud(g2d);
            }
        }
        
        private void drawStormCloud(Graphics2D g2d) {
            // Thunderstorm is a large dark cloud with lightning
            int cloudSize = size * 5;
            
            // Dark gradient for storm cloud
            GradientPaint stormGradient = new GradientPaint(
                x - cloudSize, y - cloudSize/2, new Color(30, 30, 50),
                x + cloudSize, y + cloudSize/2, new Color(10, 10, 30)
            );
            g2d.setPaint(stormGradient);
            g2d.fillOval(x - cloudSize, y - cloudSize/3, cloudSize*2, cloudSize/2);
            
            // Draw thick, layered clouds
            for (int i = 0; i < 5; i++) {
                int offsetX = -cloudSize/2 + random.nextInt(cloudSize);
                int offsetY = -cloudSize/4 + random.nextInt(cloudSize/2);
                int layerSize = cloudSize/2 + random.nextInt(cloudSize/2);
                
                g2d.setColor(new Color(40, 40, 60, 180));
                g2d.fillOval(x + offsetX, y + offsetY, layerSize, layerSize/2);
            }
            
            // Draw rain lines
            g2d.setColor(new Color(200, 200, 255, 100));
            for (int i = 0; i < 50; i++) {
                int rainX = x - cloudSize + random.nextInt(cloudSize * 2);
                int rainY = y + cloudSize/4;
                int rainLength = 10 + random.nextInt(20);
                g2d.drawLine(rainX, rainY, rainX - 2, rainY + rainLength);
            }
            
            // Draw lightning bolts
            if (System.currentTimeMillis() % 1000 < 200) {
                g2d.setColor(Color.WHITE);
                int boltX = x - cloudSize/4 + random.nextInt(cloudSize/2);
                int boltY = y + cloudSize/4;
                
                Path2D.Double bolt = new Path2D.Double();
                bolt.moveTo(boltX, boltY);
                
                for (int i = 0; i < 5; i++) {
                    boltX += (random.nextDouble() - 0.5) * 30;
                    boltY += random.nextInt(20) + 10;
                    bolt.lineTo(boltX, boltY);
                }
                
                g2d.setStroke(new BasicStroke(3));
                g2d.draw(bolt);
                
                // Add glow around lightning
                g2d.setColor(new Color(200, 200, 255, 100));
                g2d.setStroke(new BasicStroke(6));
                g2d.draw(bolt);
            }
            
            // Add storm label
            g2d.setFont(new Font("Arial", Font.BOLD, 14));
            g2d.setColor(Color.RED);
            g2d.drawString("THUNDERSTORM", x - 60, y - cloudSize/2 - 10);
            g2d.drawString("Span: " + String.format("%.1f", thunderstormSpan) + " km", x - 60, y - cloudSize/2 + 10);
        }
    }
    
    // Main method to launch the application
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Aircraft Simulation");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.add(new AircraftSimulation());
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
