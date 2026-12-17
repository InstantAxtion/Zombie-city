package com.instantaxtion.zombiesandbox;

/**
 * ((1.9.5) What the simulation looks at for everyone every step, in a class of its own that Entity builds on. Both Java
 * and Android lay a class's own fields out by size (all the references, then the numbers, then the yes-or-nos), not in
 * the order they're written, so the few fields every loop reads were spread over the whole of each person, well over a
 * kilobyte. A parent class's fields come first, all together: two or three fetches from memory for each of eighty
 * thousand people, instead of five or six.)
 */
abstract class EntityCore {
    /*
     * ((13.5) What the simulation looks at for everyone every step - what they are, where, how they are, and how
     * often they need thinking about - declared first and together, so it sits side by side in memory: looking at
     * each of thirty thousand people used to mean fetching four or five scattered pieces of them.)
     */
    boolean dead, removed;
    Entity leader;
    int type, role, task;
    float x, y, vx, vy, angle;
    float hp, maxHp, radius, speed, runSpeed, mass = 1f;
    float fleeTimer, stun, charge, noiseTimer, vaultT;
    int lodZ, lodZAt, lodH, lodHAt, followerFrame, nameSeed;
    /** (10.31) How many frames' worth this one moves this frame: 1, or for the calm off screen 3 every third frame (0 between). */
    transient int lodStep = 1;

    // Desired movement for this tick: unit direction and speed.
    float mx, my, want;

    /** Bitten: turns when infectTimer runs out. Aiming: holding still to shoot. */
    boolean infected, aiming;
    /** Knows the dead are walking: no more everyday life, only getting somewhere safe. */
    boolean aware;
    /** A car this civilian has flagged down and is running to. */
    Fleet.Vehicle ride;
    /** The fire engine or patrol car this person crews (null if none). */
    Fleet.Vehicle rig;
}
