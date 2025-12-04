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
 * The {@code ParticleSystem} class creates and manages animated star particles
 * used for background ambiance, boss level effects, and victory celebrations.
 *
 * <p>This system supports:
 * <ul>
 *     <li>Normal floating star particles</li>
 *     <li>Boss mode: Faster, red, more aggressive particles with pulse effects</li>
 *     <li>Victory mode: Colorful explosion-style particles with fade & sparkle</li>
 * </ul>
 *
 * It provides start/stop, pause/resume, and mode switching functionality.
 */
public class ParticleSystem {

    /** The JavaFX container holding all particle nodes. */
    private final Pane container;

    /** List of active particles currently displayed. */
    private final List<Particle> particles;

    /** Random instance for randomized particle attributes. */
    private final Random random;

    /** Main update loop (≈60 FPS). */
    private Timeline particleUpdateLoop;

    /** Special boss pulse animation timeline. */
    private Timeline bossPulseTimeline;

    // Particle counts based on modes
    private static final int PARTICLE_COUNT = 30;
    private static final int BOSS_PARTICLE_COUNT = 60;
    private static final int VICTORY_PARTICLE_COUNT = 100;

    // Size settings
    private static final double MIN_SIZE = 1.5;
    private static final double MAX_SIZE = 4.0;
    private static final double BOSS_MIN_SIZE = 2.0;
    private static final double BOSS_MAX_SIZE = 5.0;

    // Speed settings
    private static final double MIN_SPEED = 0.5;
    private static final double MAX_SPEED = 2.0;
    private static final double BOSS_MIN_SPEED = 1.0;
    private static final double BOSS_MAX_SPEED = 3.0;

    // Opacity settings
    private static final double MIN_OPACITY = 0.3;
    private static final double MAX_OPACITY = 0.8;
    private static final double BOSS_MIN_OPACITY = 0.5;
    private static final double BOSS_MAX_OPACITY = 0.9;

    // Color schemes
    private static final Color NORMAL_COLOR = Color.WHITE;
    private static final Color BOSS_COLOR = Color.web("#ff0044");
    private static final Color[] VICTORY_COLORS = {
            Color.GOLD, Color.CYAN, Color.MAGENTA,
            Color.LIME, Color.ORANGE, Color.PINK
    };

    // System states
    private boolean isBossMode = false;
    private boolean isVictoryMode = false;
    private boolean isActive = false;

    /**
     * Creates a new particle system attached to the given container.
     *
     * @param container the JavaFX pane that will hold the particle nodes
     */
    public ParticleSystem(Pane container) {
        this.container = container;
        this.particles = new ArrayList<>();
        this.random = new Random();
    }

    /**
     * Starts the particle system, initializing particles and launching
     * the update loop.
     *
     * <p>If no container is assigned, the system prints an error and does not start.</p>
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
     * Creates particles based on the currently active mode (normal, boss, victory).
     * Clears old particles before creating new ones.
     */
    private void createParticles() {
        int particleCount = getCurrentParticleCount();

        // Remove old particles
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
     * Determines particle count based on the current system mode.
     *
     * @return number of particles to generate
     */
    private int getCurrentParticleCount() {
        if (isVictoryMode) return VICTORY_PARTICLE_COUNT;
        if (isBossMode) return BOSS_PARTICLE_COUNT;
        return PARTICLE_COUNT;
    }

    /**
     * Creates a single particle at the given coordinates, applying
     * attributes and randomization based on the current mode.
     *
     * @param x initial x position
     * @param y initial y position
     */
    private void createParticle(double x, double y) {
        double minSize, maxSize, minSpeed, maxSpeed, minOpacity, maxOpacity;
        Color color;

        // Mode-based parameter selection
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

        double size = minSize + random.nextDouble() * (maxSize - minSize);

        Circle particle = new Circle(size);
        particle.setFill(color);
        particle.setOpacity(minOpacity + random.nextDouble() * (maxOpacity - minOpacity));

        particle.setLayoutX(x);
        particle.setLayoutY(y);

        particle.getStyleClass().add("star-particle");
        if (size <= 2.5) particle.getStyleClass().add("star-particle-small");
        else if (size <= 3.5) particle.getStyleClass().add("star-particle-medium");
        else particle.getStyleClass().add("star-particle-large");

        double speed = minSpeed + random.nextDouble() * (maxSpeed - minSpeed);

        double angle;
        if (isVictoryMode)
            angle = random.nextDouble() * Math.PI * 2;
        else
            angle = -Math.PI / 2 + (random.nextDouble() - 0.5) * Math.PI / 3;

        double vx = Math.cos(angle) * speed * (isVictoryMode ? 1.0 : 0.3);
        double vy = Math.sin(angle) * speed;

        Particle p = new Particle(particle, vx, vy, size, color);
        particles.add(p);

        container.getChildren().add(particle);

        addTwinkleAnimation(particle);

        if (isVictoryMode) addVictorySparkleAnimation(particle);
    }

    /**
     * Adds a soft "twinkle" animation to a particle by oscillating opacity.
     *
     * @param particle the particle circle node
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
     * Adds scaling and rotation sparkle animations to victory particles.
     *
     * @param particle particle to animate
     */
    private void addVictorySparkleAnimation(Circle particle) {
        RotateTransition rotate = new RotateTransition(Duration.seconds(3 + random.nextDouble() * 4), particle);
        rotate.setByAngle(360);
        rotate.setCycleCount(Animation.INDEFINITE);
        rotate.play();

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
     * Starts the main particle update loop (≈60 FPS).
     */
    private void startUpdateLoop() {
        particleUpdateLoop = new Timeline(
                new KeyFrame(Duration.millis(16), e -> updateParticles())
        );
        particleUpdateLoop.setCycleCount(Timeline.INDEFINITE);
        particleUpdateLoop.play();
    }

    /**
     * Updates the movement, wrapping, fading, and removal of particles.
     * Also triggers creation of replacement particles in victory mode.
     */
    private void updateParticles() {
        double width = container.getPrefWidth();
        double height = container.getPrefHeight();

        List<Particle> particlesToRemove = new ArrayList<>();

        for (Particle p : particles) {
            p.circle.setLayoutX(p.circle.getLayoutX() + p.vx);
            p.circle.setLayoutY(p.circle.getLayoutY() + p.vy);

            if (isVictoryMode) {

                p.circle.setOpacity(p.circle.getOpacity() * 0.995);
                p.size *= 0.998;
                p.circle.setRadius(p.size);

                if (p.circle.getOpacity() < 0.05 || p.size < 0.5) {
                    particlesToRemove.add(p);
                }

                if (p.circle.getLayoutX() < -20) p.circle.setLayoutX(width + 20);
                if (p.circle.getLayoutX() > width + 20) p.circle.setLayoutX(-20);
                if (p.circle.getLayoutY() < -20) p.circle.setLayoutY(height + 20);
                if (p.circle.getLayoutY() > height + 20) p.circle.setLayoutY(-20);

            } else { // Normal + boss

                if (p.circle.getLayoutY() < -10) {
                    p.circle.setLayoutX(random.nextDouble() * width);
                    p.circle.setLayoutY(height + 10);
                }

                if (p.circle.getLayoutX() < -10) p.circle.setLayoutX(width + 10);
                else if (p.circle.getLayoutX() > width + 10) p.circle.setLayoutX(-10);
            }
        }

        for (Particle p : particlesToRemove) {
            container.getChildren().remove(p.circle);
            particles.remove(p);

            if (isVictoryMode && isActive) {
                createVictoryExplosion(width / 2, height / 2, 1);
            }
        }
    }

    /**
     * Enables or disables boss mode particle behavior.
     *
     * <p>Boss mode increases particle count and speed and changes color
     * to red with pulsating effects.</p>
     *
     * @param bossMode {@code true} to activate boss mode, {@code false} to return to normal mode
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
     * Starts the victory celebration mode, clearing existing particles and creating
     * explosion-style colorful particles with ongoing spawning.
     */
    public void startVictoryCelebration() {
        isVictoryMode = true;
        isBossMode = false;

        System.out.println("🎉 ParticleSystem: VICTORY CELEBRATION!");

        stopBossPulseEffect();

        for (Particle p : particles) {
            container.getChildren().remove(p.circle);
        }
        particles.clear();

        double centerX = container.getPrefWidth() / 2;
        double centerY = container.getPrefHeight() / 2;
        createVictoryExplosion(centerX, centerY, 5);

        startVictoryParticleGenerator();
    }

    /**
     * Creates a burst explosion of victory particles around a center point.
     *
     * @param centerX explosion center x
     * @param centerY explosion center y
     * @param burstCount number of burst layers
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
     * Continuously generates new victory particles from the edges of the screen
     * to maintain a dynamic celebration effect.
     */
    private void startVictoryParticleGenerator() {
        Timeline victoryGenerator = new Timeline(
                new KeyFrame(Duration.seconds(0.5), e -> {
                    if (isVictoryMode && isActive) {

                        double width = container.getPrefWidth();
                        double height = container.getPrefHeight();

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
     * Starts a pulsating scale animation for boss-mode particles.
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
     * Stops the boss pulse animation if active.
     */
    private void stopBossPulseEffect() {
        if (bossPulseTimeline != null) {
            bossPulseTimeline.stop();
            bossPulseTimeline = null;
        }
    }

    /**
     * Stops the particle system entirely, clearing all particles and stopping
     * all animations.
     */
    public void stop() {
        isActive = false;
        isVictoryMode = false;
        isBossMode = false;

        if (particleUpdateLoop != null) {
            particleUpdateLoop.stop();
        }

        stopBossPulseEffect();

        for (Particle p : particles) {
            container.getChildren().remove(p.circle);
        }
        particles.clear();

        System.out.println("✓ ParticleSystem stopped");
    }

    /**
     * Pauses all active animations and movement.
     */
    public void pause() {
        if (particleUpdateLoop != null) particleUpdateLoop.pause();
        if (bossPulseTimeline != null) bossPulseTimeline.pause();
    }

    /**
     * Resumes particle movement and pulse animations.
     */
    public void resume() {
        if (particleUpdateLoop != null) particleUpdateLoop.play();
        if (bossPulseTimeline != null && isBossMode) bossPulseTimeline.play();
    }

    /**
     * Returns whether boss mode is active.
     *
     * @return true if boss mode is running
     */
    public boolean isBossMode() {
        return isBossMode;
    }

    /**
     * Returns whether victory mode is active.
     *
     * @return true if victory mode is running
     */
    public boolean isVictoryMode() {
        return isVictoryMode;
    }

    /**
     * Returns whether the system is currently active.
     *
     * @return true if running
     */
    public boolean isActive() {
        return isActive;
    }

    /**
     * Inner class representing individual particle data such as velocity, size,
     * color, and the JavaFX shape node.
     */
    private static class Particle {

        /** The circle representing the particle visually. */
        Circle circle;

        /** Horizontal velocity. */
        double vx;

        /** Vertical velocity. */
        double vy;

        /** Current size (radius). */
        double size;

        /** Original color of the particle. */
        Color originalColor;

        /**
         * Creates a new particle instance.
         *
         * @param circle the JavaFX circle node
         * @param vx horizontal speed
         * @param vy vertical speed
         * @param size initial size
         * @param color original color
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
