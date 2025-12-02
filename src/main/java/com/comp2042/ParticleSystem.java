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
 * Adds subtle animated particles that drift across the game area
 */
public class ParticleSystem {

    private final Pane container;
    private final List<Particle> particles;
    private final Random random;
    private Timeline particleUpdateLoop;

    private static final int PARTICLE_COUNT = 30;
    private static final double MIN_SIZE = 1.5;
    private static final double MAX_SIZE = 4.0;
    private static final double MIN_SPEED = 0.5;
    private static final double MAX_SPEED = 2.0;
    private static final double MIN_OPACITY = 0.3;
    private static final double MAX_OPACITY = 0.8;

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

        createParticles();
        startUpdateLoop();

        System.out.println("✓ ParticleSystem started with " + PARTICLE_COUNT + " particles");
    }

    /**
     * Create initial particles
     */
    private void createParticles() {
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            createParticle(
                    random.nextDouble() * container.getPrefWidth(),
                    random.nextDouble() * container.getPrefHeight()
            );
        }
    }

    /**
     * Create a single particle
     */
    private void createParticle(double x, double y) {
        // Random size
        double size = MIN_SIZE + random.nextDouble() * (MAX_SIZE - MIN_SIZE);

        // Create circle for particle
        Circle particle = new Circle(size);
        particle.setFill(Color.WHITE);
        particle.setOpacity(MIN_OPACITY + random.nextDouble() * (MAX_OPACITY - MIN_OPACITY));

        // Position
        particle.setLayoutX(x);
        particle.setLayoutY(y);

        // Style class for CSS effects
        particle.getStyleClass().add("star-particle");

        // Random speed
        double speed = MIN_SPEED + random.nextDouble() * (MAX_SPEED - MIN_SPEED);

        // Random direction (mostly upward with some drift)
        double angle = -Math.PI / 2 + (random.nextDouble() - 0.5) * Math.PI / 3;
        double vx = Math.cos(angle) * speed * 0.3; // Reduced horizontal movement
        double vy = Math.sin(angle) * speed;

        // Create particle data
        Particle p = new Particle(particle, vx, vy, size);
        particles.add(p);

        // Add to container
        container.getChildren().add(particle);

        // Add twinkle animation
        addTwinkleAnimation(particle);
    }

    /**
     * Add subtle twinkle animation to particle
     */
    private void addTwinkleAnimation(Circle particle) {
        double baseDuration = 2000 + random.nextDouble() * 3000;

        Timeline twinkle = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(particle.opacityProperty(), particle.getOpacity())),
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

        for (Particle p : particles) {
            // Update position
            p.circle.setLayoutX(p.circle.getLayoutX() + p.vx);
            p.circle.setLayoutY(p.circle.getLayoutY() + p.vy);

            // Wrap around screen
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

    /**
     * Stop the particle system
     */
    public void stop() {
        if (particleUpdateLoop != null) {
            particleUpdateLoop.stop();
        }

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
    }

    /**
     * Resume particle animations
     */
    public void resume() {
        if (particleUpdateLoop != null) {
            particleUpdateLoop.play();
        }
    }

    /**
     * Inner class to store particle data
     */
    private static class Particle {
        Circle circle;
        double vx; // velocity x
        double vy; // velocity y
        double size;

        Particle(Circle circle, double vx, double vy, double size) {
            this.circle = circle;
            this.vx = vx;
            this.vy = vy;
            this.size = size;
        }
    }
}