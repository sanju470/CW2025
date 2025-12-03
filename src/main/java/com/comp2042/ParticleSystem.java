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
 * ParticleSystem - Creates floating star particles for background ambiance
 * Enhanced with boss mode effects and victory celebration particles
 */
public class ParticleSystem {

    private final Pane container;
    private final List<Particle> particles;
    private final Random random;
    private Timeline particleUpdateLoop;
    private Timeline bossPulseTimeline;

    private static final int PARTICLE_COUNT = 30;
    private static final int BOSS_PARTICLE_COUNT = 60;
    private static final int VICTORY_PARTICLE_COUNT = 100;

    private static final double MIN_SIZE = 1.5;
    private static final double MAX_SIZE = 4.0;
    private static final double BOSS_MIN_SIZE = 2.0;
    private static final double BOSS_MAX_SIZE = 5.0;

    private static final double MIN_SPEED = 0.5;
    private static final double MAX_SPEED = 2.0;
    private static final double BOSS_MIN_SPEED = 1.0;
    private static final double BOSS_MAX_SPEED = 3.0;

    private static final double MIN_OPACITY = 0.3;
    private static final double MAX_OPACITY = 0.8;
    private static final double BOSS_MIN_OPACITY = 0.5;
    private static final double BOSS_MAX_OPACITY = 0.9;

    // Color schemes
    private static final Color NORMAL_COLOR = Color.WHITE;
    private static final Color BOSS_COLOR = Color.web("#ff0044");
    private static final Color[] VICTORY_COLORS = {
            Color.GOLD,
            Color.CYAN,
            Color.MAGENTA,
            Color.LIME,
            Color.ORANGE,
            Color.PINK
    };

    // System states
    private boolean isBossMode = false;
    private boolean isVictoryMode = false;
    private boolean isActive = false;

    public ParticleSystem(Pane container) {
        this.container = container;
        this.particles = new ArrayList<>();
        this.random = new Random();
    }

    /**
     * Start the particle system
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
     * Create initial particles
     */
    private void createParticles() {
        int particleCount = getCurrentParticleCount();

        // Clear existing particles first
        for (Particle p : particles) {
            container.getChildren().remove(p.circle);
        }
        particles.clear();

        for (int i = 0; i < particleCount; i++) {
            createParticle(
                    random.nextDouble() * container.getPrefWidth(),
                    random.nextDouble() * container.getPrefHeight()
            );
        }
    }

    /**
     * Get particle count based on current mode
     */
    private int getCurrentParticleCount() {
        if (isVictoryMode) return VICTORY_PARTICLE_COUNT;
        if (isBossMode) return BOSS_PARTICLE_COUNT;
        return PARTICLE_COUNT;
    }

    /**
     * Create a single particle
     */
    private void createParticle(double x, double y) {
        // Determine particle parameters based on mode
        double minSize, maxSize, minSpeed, maxSpeed, minOpacity, maxOpacity;
        Color color;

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

        // Random size
        double size = minSize + random.nextDouble() * (maxSize - minSize);

        // Create circle for particle
        Circle particle = new Circle(size);
        particle.setFill(color);
        particle.setOpacity(minOpacity + random.nextDouble() * (maxOpacity - minOpacity));

        // Position
        particle.setLayoutX(x);
        particle.setLayoutY(y);

        // Style class for CSS effects
        particle.getStyleClass().add("star-particle");
        if (size <= 2.5) particle.getStyleClass().add("star-particle-small");
        else if (size <= 3.5) particle.getStyleClass().add("star-particle-medium");
        else particle.getStyleClass().add("star-particle-large");

        // Speed
        double speed = minSpeed + random.nextDouble() * (maxSpeed - minSpeed);

        // Random direction
        double angle;
        if (isVictoryMode) {
            // Victory particles explode in all directions
            angle = random.nextDouble() * Math.PI * 2;
        } else {
            // Normal and boss particles mostly float upward
            angle = -Math.PI / 2 + (random.nextDouble() - 0.5) * Math.PI / 3;
        }

        double vx = Math.cos(angle) * speed * (isVictoryMode ? 1.0 : 0.3);
        double vy = Math.sin(angle) * speed;

        // Create particle data
        Particle p = new Particle(particle, vx, vy, size, color);
        particles.add(p);

        // Add to container
        container.getChildren().add(particle);

        // Add twinkle animation
        addTwinkleAnimation(particle);

        // Victory particles get extra sparkle
        if (isVictoryMode) {
            addVictorySparkleAnimation(particle);
        }
    }

    /**
     * Add subtle twinkle animation to particle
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
     * Add special sparkle animation for victory particles
     */
    private void addVictorySparkleAnimation(Circle particle) {
        // Random rotation
        RotateTransition rotate = new RotateTransition(Duration.seconds(3 + random.nextDouble() * 4), particle);
        rotate.setByAngle(360);
        rotate.setCycleCount(Animation.INDEFINITE);
        rotate.play();

        // Scale animation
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
     * Start the particle update loop
     */
    private void startUpdateLoop() {
        particleUpdateLoop = new Timeline(
                new KeyFrame(Duration.millis(16), e -> updateParticles()) // ~60 FPS
        );
        particleUpdateLoop.setCycleCount(Timeline.INDEFINITE);
        particleUpdateLoop.play();
    }

    /**
     * Update all particles
     */
    private void updateParticles() {
        double width = container.getPrefWidth();
        double height = container.getPrefHeight();

        List<Particle> particlesToRemove = new ArrayList<>();

        for (Particle p : particles) {
            // Update position
            p.circle.setLayoutX(p.circle.getLayoutX() + p.vx);
            p.circle.setLayoutY(p.circle.getLayoutY() + p.vy);

            // Check boundaries based on mode
            if (isVictoryMode) {
                // Victory particles explode and fade out
                p.circle.setOpacity(p.circle.getOpacity() * 0.995);
                p.size *= 0.998;
                p.circle.setRadius(p.size);

                // Remove faded out particles
                if (p.circle.getOpacity() < 0.05 || p.size < 0.5) {
                    particlesToRemove.add(p);
                }

                // Wrap around screen
                if (p.circle.getLayoutX() < -20) p.circle.setLayoutX(width + 20);
                if (p.circle.getLayoutX() > width + 20) p.circle.setLayoutX(-20);
                if (p.circle.getLayoutY() < -20) p.circle.setLayoutY(height + 20);
                if (p.circle.getLayoutY() > height + 20) p.circle.setLayoutY(-20);

            } else {
                // Normal and boss mode - wrap around
                if (p.circle.getLayoutY() < -10) {
                    // Particle went off top - respawn at bottom
                    p.circle.setLayoutX(random.nextDouble() * width);
                    p.circle.setLayoutY(height + 10);
                }

                if (p.circle.getLayoutX() < -10) {
                    p.circle.setLayoutX(width + 10);
                } else if (p.circle.getLayoutX() > width + 10) {
                    p.circle.setLayoutX(-10);
                }
            }
        }

        // Remove faded particles in victory mode
        for (Particle p : particlesToRemove) {
            container.getChildren().remove(p.circle);
            particles.remove(p);

            // Create new victory particles to maintain count
            if (isVictoryMode && isActive) {
                createVictoryExplosion(width / 2, height / 2, 1);
            }
        }
    }

    /**
     * Set boss mode for particle effects
     * @param bossMode true for boss mode, false for normal mode
     */
    public void setBossMode(boolean bossMode) {
        if (this.isBossMode == bossMode && !isVictoryMode) {
            return; // Already in the desired mode
        }

        this.isBossMode = bossMode;
        this.isVictoryMode = false;

        System.out.println("✓ ParticleSystem: " + (bossMode ? "BOSS MODE ACTIVATED" : "Normal mode"));

        // Recreate particles with new settings
        createParticles();

        // Start boss pulse effect
        if (bossMode) {
            startBossPulseEffect();
        } else {
            stopBossPulseEffect();
        }
    }

    /**
     * Start victory celebration particle effects
     */
    public void startVictoryCelebration() {
        isVictoryMode = true;
        isBossMode = false;

        System.out.println("🎉 ParticleSystem: VICTORY CELEBRATION!");

        // Stop any boss effects
        stopBossPulseEffect();

        // Clear existing particles
        for (Particle p : particles) {
            container.getChildren().remove(p.circle);
        }
        particles.clear();

        // Create victory explosion
        double centerX = container.getPrefWidth() / 2;
        double centerY = container.getPrefHeight() / 2;
        createVictoryExplosion(centerX, centerY, 5);

        // Start victory particle generation
        startVictoryParticleGenerator();
    }

    /**
     * Create a victory explosion of particles
     */
    private void createVictoryExplosion(double centerX, double centerY, int burstCount) {
        for (int i = 0; i < burstCount; i++) {
            for (int j = 0; j < VICTORY_PARTICLE_COUNT / burstCount; j++) {
                // Random position around center
                double angle = random.nextDouble() * Math.PI * 2;
                double distance = random.nextDouble() * 50;
                double x = centerX + Math.cos(angle) * distance;
                double y = centerY + Math.sin(angle) * distance;

                createParticle(x, y);
            }
        }
    }

    /**
     * Start generating victory particles continuously
     */
    private void startVictoryParticleGenerator() {
        Timeline victoryGenerator = new Timeline(
                new KeyFrame(Duration.seconds(0.5), e -> {
                    if (isVictoryMode && isActive) {
                        // Add new victory particles from random edges
                        double width = container.getPrefWidth();
                        double height = container.getPrefHeight();

                        int side = random.nextInt(4);
                        double x, y;

                        switch (side) {
                            case 0: // Top
                                x = random.nextDouble() * width;
                                y = -10;
                                break;
                            case 1: // Right
                                x = width + 10;
                                y = random.nextDouble() * height;
                                break;
                            case 2: // Bottom
                                x = random.nextDouble() * width;
                                y = height + 10;
                                break;
                            default: // Left
                                x = -10;
                                y = random.nextDouble() * height;
                                break;
                        }

                        createParticle(x, y);
                    }
                })
        );
        victoryGenerator.setCycleCount(Animation.INDEFINITE);
        victoryGenerator.play();
    }

    /**
     * Start boss pulse effect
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
     * Stop boss pulse effect
     */
    private void stopBossPulseEffect() {
        if (bossPulseTimeline != null) {
            bossPulseTimeline.stop();
            bossPulseTimeline = null;
        }
    }

    /**
     * Stop the particle system
     */
    public void stop() {
        isActive = false;
        isVictoryMode = false;
        isBossMode = false;

        if (particleUpdateLoop != null) {
            particleUpdateLoop.stop();
        }

        stopBossPulseEffect();

        // Remove all particles from container
        for (Particle p : particles) {
            container.getChildren().remove(p.circle);
        }
        particles.clear();

        System.out.println("✓ ParticleSystem stopped");
    }

    /**
     * Pause particle animations
     */
    public void pause() {
        if (particleUpdateLoop != null) {
            particleUpdateLoop.pause();
        }
        if (bossPulseTimeline != null) {
            bossPulseTimeline.pause();
        }
    }

    /**
     * Resume particle animations
     */
    public void resume() {
        if (particleUpdateLoop != null) {
            particleUpdateLoop.play();
        }
        if (bossPulseTimeline != null && isBossMode) {
            bossPulseTimeline.play();
        }
    }

    /**
     * Get current boss mode status
     */
    public boolean isBossMode() {
        return isBossMode;
    }

    /**
     * Get victory mode status
     */
    public boolean isVictoryMode() {
        return isVictoryMode;
    }

    /**
     * Check if system is active
     */
    public boolean isActive() {
        return isActive;
    }

    /**
     * Inner class to store particle data
     */
    private static class Particle {
        Circle circle;
        double vx; // velocity x
        double vy; // velocity y
        double size;
        Color originalColor;

        Particle(Circle circle, double vx, double vy, double size, Color color) {
            this.circle = circle;
            this.vx = vx;
            this.vy = vy;
            this.size = size;
            this.originalColor = color;
        }
    }
}