package com.ancient;

public enum Difficulty {
    CASUAL("Casual", 1.00f, 0.0, 0.0, 20f, 0xFFE8E8E8, "Standard."),
    VETERAN("Veteran", 1.10f, -0.50, 0.0, 20f, 0xFF4C8CFF, "+10% damage taken, -50% health"),
    INFERNUM("Infernum", 1.25f, -0.50, -0.15, 20f, 0xFFFF7A1A, "+25% damage, -50% health, -15% speed"),
    MASOCHIST("Masochist", 2.10f, -0.80, -0.25, 19f, 0xFFD0142C, "+110% damage, -80% health, -25% speed, -5% stamina");

    public final String label, description;
    public final float damage, maxStamina;
    public final double health, speed;
    public final int color;

    Difficulty(String label, float damage, double health, double speed, float stamina, int color, String description) {
        this.label = label; this.damage = damage; this.health = health; this.speed = speed;
        this.maxStamina = stamina; this.color = color; this.description = description;
    }
}
