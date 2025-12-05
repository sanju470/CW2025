package com.comp2042;

import javafx.animation.*;
import javafx.scene.layout.Pane;
import javafx.scene.shape.Circle;
import javafx.scene.paint.Color;
import javafx.util.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Particle system for creating visual effects like falling stars, boss mode effects,
 * and victory celebrations. Manages particle creation, animation, and lifecycle.
 */
public class ParticleSystem {

    private final Pane container;
    private final List<Particle> particles;
    private final Random random;

    private Timeline particleUpdateLoop;
    private Timeline bossPulseTimeline;

    // Particle count constants for different modes
    private static final int PARTICLE_COUNT = 30;
    private static final int BOSS_PARTICLE_COUNT = 60;
    private static final int VICTORY_PARTICLE_COUNT = 100;

    // Particle size ranges
    private static final double MIN_SIZE = 1.5;
    private static final double MAX_SIZE = 4.0;
    private static final double BOSS_MIN_SIZE = 2.0;
    private static final double BOSS_MAX_SIZE = 5.0;

    // Particle speed ranges
    private static final double MIN_SPEED = 0.5;
    private static final double MAX_SPEED = 2.0;
    private static final double BOSS_MIN_SPEED = 1.0;
    private static final double BOSS_MAX_SPEED = 3.0;

    // Particle opacity ranges
    private static final double MIN_OPACITY = 0.3;
    private static final double MAX_OPACITY = 0.8;
    private static final double BOSS_MIN_OPACITY = 0.5;
    private static final double BOSS_MAX_OPACITY = 0.9;

    // Color schemes for different modes
    private static final Color NORMAL_COLOR = Color.WHITE;
    private static final Color BOSS_COLOR = Color.web("#ff0044");
    private static final Color[] VICTORY_COLORS = {
            Color.GOLD, Color.CYAN, Color.MAGENTA,
            Color.LIME, Color.ORANGE, Color.PINK
    };

    private boolean isBossMode = false;
    private boolean isVictoryMode = false;
    private boolean isActive = false;

    /**
     * Constructs a ParticleSystem that will add particles to the specified container.
     *
     * @param container The JavaFX Pane where particles will be rendered
     */
    public ParticleSystem(Pane container) {
        this.container = container;
        this.particles = new ArrayList<>();
        this.random = new Random();
    }

    /**
     * Starts the particle system with default normal mode particles.
     */
    public void start() {
        if (container == null) {
            System.err.println("⚠ ParticleSystem: Container is null");
            return;
        }

        isActive = true;
        createParticles();
        startUpdateLoop();

        System.out.println("✓ ParticleSystem started with " + PARTICLE_COUNT + " particles");
    }

    /**
     * Creates initial particles based on current mode (normal, boss, or victory).
     */
    private void createParticles() {
        int particleCount = getCurrentParticleCount();

        // Clear existing particles
        for (Particle p : particles) {
            container.getChildren().remove(p.circle);
        }
        particles.clear();

        // Create new particles
        for (int i = 0; i < particleCount; i++) {
            createParticle(
                    random.nextDouble() * container.getPrefWidth(),
                    random.nextDouble() * container.getPrefHeight()
            );
        }
    }

    /**
     * Gets the particle count based on current mode.
     *
     * @return Number of particles to create
     */
    private int getCurrentParticleCount() {
        if (isVictoryMode) return VICTORY_PARTICLE_COUNT;
        if (isBossMode) return BOSS_PARTICLE_COUNT;
        return PARTICLE_COUNT;
    }

    /**
     * Creates a single particle with properties based on current mode.
     *
     * @param x Initial x-coordinate of the particle
     * @param y Initial y-coordinate of the particle
     */
    private void createParticle(double x, double y) {
        double minSize, maxSize, minSpeed, maxSpeed, minOpacity, maxOpacity;
        Color color;

        // Set parameters based on current mode
        if (isVictoryMode) {
            minSize = 2.0;
            maxSize = 6.0;
            minSpeed = 1.0;
            maxSpeed = 4.0;
            minOpacity = 0.6;
            maxOpacity = 1.0;
            color = VICTORY_COLORS[random.nextInt(VICTORY_COLORS.length)];
        } else if (isBossMode) {
            minSize = BOSS_MIN_SIZE;
            maxSize = BOSS_MAX_SIZE;
            minSpeed = BOSS_MIN_SPEED;
            maxSpeed = BOSS_MAX_SPEED;
            minOpacity = BOSS_MIN_OPACITY;
            maxOpacity = BOSS_MAX_OPACITY;
            color = BOSS_COLOR;
        } else {
            minSize = MIN_SIZE;
            maxSize = MAX_SIZE;
            minSpeed = MIN_SPEED;
            maxSpeed = MAX_SPEED;
            minOpacity = MIN_OPACITY;
            maxOpacity = MAX_OPACITY;
            color = NORMAL_COLOR;
        }

        // Randomize particle properties within ranges
        double size = minSize + random.nextDouble() * (maxSize - minSize);

        Circle particle = new Circle(size);
        particle.setFill(color);
        particle.setOpacity(minOpacity + random.nextDouble() * (maxOpacity - minOpacity));

        particle.setLayoutX(x);
        particle.setLayoutY(y);

        // Add CSS classes for styling
        particle.getStyleClass().add("star-particle");
        if (size <= 2.5) particle.getStyleClass().add("star-particle-small");
        else if (size <= 3.5) particle.getStyleClass().add("star-particle-medium");
        else particle.getStyleClass().add("star-particle-large");

        double speed = minSpeed + random.nextDouble() * (maxSpeed - minSpeed);

        // Set initial movement direction
        double angle;
        if (isVictoryMode)
            angle = random.nextDouble() * Math.PI * 2; // All directions for victory
        else
            angle = -Math.PI / 2 + (random.nextDouble() - 0.5) * Math.PI / 3; // Mostly downward

        double vx = Math.cos(angle) * speed * (isVictoryMode ? 1.0 : 0.3);
        double vy = Math.sin(angle) * speed;

        // Create and store particle
        Particle p = new Particle(particle, vx, vy, size, color);
        particles.add(p);

        container.getChildren().add(particle);

        // Add animations
        addTwinkleAnimation(particle);

        if (isVictoryMode) addVictorySparkleAnimation(particle);
    }

    /**
     * Adds a twinkling (opacity pulse) animation to a particle.
     *
     * @param particle The particle circle to animate
     */
    private void addTwinkleAnimation(Circle particle) {
        double baseDuration = 2000 + random.nextDouble() * 3000;

        Timeline twinkle = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(particle.opacityProperty(), particle.getOpacity())),
                new KeyFrame(Duration.millis(baseDuration / 2),
                        new KeyValue(particle.opacityProperty(),
                                Math.min(particle.getOpacity() + 0.2, MAX_OPACITY))),
                new KeyFrame(Duration.millis(baseDuration),
                        new KeyValue(particle.opacityProperty(), particle.getOpacity()))
        );

        twinkle.setCycleCount(Timeline.INDEFINITE);
        twinkle.play();
    }

    /**
     * Adds victory-specific sparkle animations (rotation and scaling).
     *
     * @param particle The particle circle to animate
     */
    private void addVictorySparkleAnimation(Circle particle) {
        // Rotation animation
        RotateTransition rotate = new RotateTransition(Duration.seconds(3 + random.nextDouble() * 4), particle);
        rotate.setByAngle(360);
        rotate.setCycleCount(Animation.INDEFINITE);
        rotate.play();

        // Scale pulse animation
        Timeline scaleTimeline = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(particle.scaleXProperty(), 1.0),
                        new KeyValue(particle.scaleYProperty(), 1.0)),
                new KeyFrame(Duration.millis(1500),
                        new KeyValue(particle.scaleXProperty(), 1.3),
                        new KeyValue(particle.scaleYProperty(), 1.3)),
                new KeyFrame(Duration.millis(3000),
                        new KeyValue(particle.scaleXProperty(), 1.0),
                        new KeyValue(particle.scaleYProperty(), 1.0))
        );
        scaleTimeline.setCycleCount(Animation.INDEFINITE);
        scaleTimeline.play();
    }

    /**
     * Starts the main particle update loop (runs at ~60 FPS).
     */
    private void startUpdateLoop() {
        particleUpdateLoop = new Timeline(
                new KeyFrame(Duration.millis(16), e -> updateParticles())
        );
        particleUpdateLoop.setCycleCount(Timeline.INDEFINITE);
        particleUpdateLoop.play();
    }

    /**
     * Updates all particle positions and handles lifecycle.
     */
    private void updateParticles() {
        double width = container.getPrefWidth();
        double height = container.getPrefHeight();

        List<Particle> particlesToRemove = new ArrayList<>();

        for (Particle p : particles) {
            // Update position
            p.circle.setLayoutX(p.circle.getLayoutX() + p.vx);
            p.circle.setLayoutY(p.circle.getLayoutY() + p.vy);

            if (isVictoryMode) {
                // Victory mode: fade out, shrink, and wrap around screen
                p.circle.setOpacity(p.circle.getOpacity() * 0.995);
                p.size *= 0.998;
                p.circle.setRadius(p.size);

                // Remove when too small or transparent
                if (p.circle.getOpacity() < 0.05 || p.size < 0.5) {
                    particlesToRemove.add(p);
                }

                // Screen wrapping
                if (p.circle.getLayoutX() < -20) p.circle.setLayoutX(width + 20);
                if (p.circle.getLayoutX() > width + 20) p.circle.setLayoutX(-20);
                if (p.circle.getLayoutY() < -20) p.circle.setLayoutY(height + 20);
                if (p.circle.getLayoutY() > height + 20) p.circle.setLayoutY(-20);

            } else {
                // Normal/Boss mode: recycle particles when they go off screen
                if (p.circle.getLayoutY() < -10) {
                    p.circle.setLayoutX(random.nextDouble() * width);
                    p.circle.setLayoutY(height + 10);
                }

                // Horizontal screen wrapping
                if (p.circle.getLayoutX() < -10) p.circle.setLayoutX(width + 10);
                else if (p.circle.getLayoutX() > width + 10) p.circle.setLayoutX(-10);
            }
        }

        // Remove old particles and create new ones in victory mode
        for (Particle p : particlesToRemove) {
            container.getChildren().remove(p.circle);
            particles.remove(p);

            if (isVictoryMode && isActive) {
                createVictoryExplosion(width / 2, height / 2, 1);
            }
        }
    }

    /**
     * Switches between normal and boss mode particle effects.
     *
     * @param bossMode true to activate boss mode, false for normal mode
     */
    public void setBossMode(boolean bossMode) {
        if (this.isBossMode == bossMode && !isVictoryMode) return;

        this.isBossMode = bossMode;
        this.isVictoryMode = false;

        System.out.println("✓ ParticleSystem: " + (bossMode ? "BOSS MODE ACTIVATED" : "Normal mode"));

        createParticles();

        if (bossMode) startBossPulseEffect();
        else stopBossPulseEffect();
    }

    /**
     * Activates victory celebration mode with colorful, energetic particles.
     */
    public void startVictoryCelebration() {
        isVictoryMode = true;
        isBossMode = false;

        System.out.println("🎉 ParticleSystem: VICTORY CELEBRATION!");

        stopBossPulseEffect();

        // Clear existing particles
        for (Particle p : particles) {
            container.getChildren().remove(p.circle);
        }
        particles.clear();

        // Create initial victory explosion
        double centerX = container.getPrefWidth() / 2;
        double centerY = container.getPrefHeight() / 2;
        createVictoryExplosion(centerX, centerY, 5);

        startVictoryParticleGenerator();
    }

    /**
     * Creates a circular explosion of particles at the specified location.
     *
     * @param centerX X-coordinate of explosion center
     * @param centerY Y-coordinate of explosion center
     * @param burstCount Number of particle bursts in the explosion
     */
    private void createVictoryExplosion(double centerX, double centerY, int burstCount) {
        for (int i = 0; i < burstCount; i++) {
            for (int j = 0; j < VICTORY_PARTICLE_COUNT / burstCount; j++) {
                double angle = random.nextDouble() * Math.PI * 2;
                double distance = random.nextDouble() * 50;

                double x = centerX + Math.cos(angle) * distance;
                double y = centerY + Math.sin(angle) * distance;

                createParticle(x, y);
            }
        }
    }

    /**
     * Starts continuous particle generation for victory mode.
     */
    private void startVictoryParticleGenerator() {
        Timeline victoryGenerator = new Timeline(
                new KeyFrame(Duration.seconds(0.5), e -> {
                    if (isVictoryMode && isActive) {
                        double width = container.getPrefWidth();
                        double height = container.getPrefHeight();

                        // Generate particles from screen edges
                        int side = random.nextInt(4);
                        double x, y;

                        switch (side) {
                            case 0: x = random.nextDouble() * width; y = -10; break;
                            case 1: x = width + 10; y = random.nextDouble() * height; break;
                            case 2: x = random.nextDouble() * width; y = height + 10; break;
                            default: x = -10; y = random.nextDouble() * height; break;
                        }

                        createParticle(x, y);
                    }
                })
        );

        victoryGenerator.setCycleCount(Animation.INDEFINITE);
        victoryGenerator.play();
    }

    /**
     * Starts the boss mode pulse effect (periodic scaling of red particles).
     */
    private void startBossPulseEffect() {
        stopBossPulseEffect();

        bossPulseTimeline = new Timeline(
                new KeyFrame(Duration.ZERO, e -> {
                    for (Particle p : particles) {
                        if (p.circle.getFill().equals(BOSS_COLOR)) {
                            p.circle.setScaleX(1.0);
                            p.circle.setScaleY(1.0);
                        }
                    }
                }),
                new KeyFrame(Duration.millis(500), e -> {
                    for (Particle p : particles) {
                        if (p.circle.getFill().equals(BOSS_COLOR)) {
                            p.circle.setScaleX(1.2);
                            p.circle.setScaleY(1.2);
                        }
                    }
                }),
                new KeyFrame(Duration.millis(1000), e -> {
                    for (Particle p : particles) {
                        if (p.circle.getFill().equals(BOSS_COLOR)) {
                            p.circle.setScaleX(1.0);
                            p.circle.setScaleY(1.0);
                        }
                    }
                })
        );

        bossPulseTimeline.setCycleCount(Animation.INDEFINITE);
        bossPulseTimeline.play();
    }

    /**
     * Stops the boss mode pulse effect.
     */
    private void stopBossPulseEffect() {
        if (bossPulseTimeline != null) {
            bossPulseTimeline.stop();
            bossPulseTimeline = null;
        }
    }

    /**
     * Stops the particle system and cleans up all resources.
     */
    public void stop() {
        isActive = false;
        isVictoryMode = false;
        isBossMode = false;

        if (particleUpdateLoop != null) {
            particleUpdateLoop.stop();
        }

        stopBossPulseEffect();

        // Remove all particles from display
        for (Particle p : particles) {
            container.getChildren().remove(p.circle);
        }
        particles.clear();

        System.out.println("✓ ParticleSystem stopped");
    }

    /**
     * Pauses all particle animations.
     */
    public void pause() {
        if (particleUpdateLoop != null) particleUpdateLoop.pause();
        if (bossPulseTimeline != null) bossPulseTimeline.pause();
    }

    /**
     * Resumes all particle animations.
     */
    public void resume() {
        if (particleUpdateLoop != null) particleUpdateLoop.play();
        if (bossPulseTimeline != null && isBossMode) bossPulseTimeline.play();
    }

    /**
     * Checks if boss mode is active.
     *
     * @return true if boss mode is active, false otherwise
     */
    public boolean isBossMode() {
        return isBossMode;
    }

    /**
     * Checks if victory mode is active.
     *
     * @return true if victory mode is active, false otherwise
     */
    public boolean isVictoryMode() {
        return isVictoryMode;
    }

    /**
     * Checks if the particle system is active.
     *
     * @return true if system is active, false if stopped
     */
    public boolean isActive() {
        return isActive;
    }

    /**
     * Internal class representing a single particle.
     */
    private static class Particle {
        Circle circle;
        double vx;
        double vy;
        double size;
        Color originalColor;

        /**
         * Constructs a particle.
         *
         * @param circle The visual representation
         * @param vx Horizontal velocity
         * @param vy Vertical velocity
         * @param size Particle radius
         * @param color Particle color
         */
        Particle(Circle circle, double vx, double vy, double size, Color color) {
            this.circle = circle;
            this.vx = vx;
            this.vy = vy;
            this.size = size;
            this.originalColor = color;
        }
    }
}