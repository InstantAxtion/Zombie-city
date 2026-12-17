package com.instantaxtion.zombiesandbox;

import java.util.ArrayList;

/**
 * ((31.3) What the world's drawing goes through, copied at the start of each frame while the simulation is still:
 * with the simulation's next step running on its own thread while the city is drawn (GameView.startSim), the live
 * lists can have people and vehicles added and taken away under the drawing's feet. The people and things in them
 * are the live ones - a position read mid-step is at most a step out - but the lists stay put for the frame.
 */
final class DrawLists {
    final ArrayList<Entity> entities = new ArrayList<Entity>(), overwatch = new ArrayList<Entity>();
    final ArrayList<Fleet.Vehicle> vehicles = new ArrayList<Fleet.Vehicle>();
    final ArrayList<World.Bird> birds = new ArrayList<World.Bird>();
    final ArrayList<World.Pickup> pickups = new ArrayList<World.Pickup>();
    final ArrayList<World.InfectionZone> infection = new ArrayList<World.InfectionZone>();
    final ArrayList<World.Holdout> holdouts = new ArrayList<World.Holdout>();
    final ArrayList<World.Grenade> grenades = new ArrayList<World.Grenade>();
    final ArrayList<World.Explosion> explosions = new ArrayList<World.Explosion>();
    final ArrayList<World.Drone> drones = new ArrayList<World.Drone>();
    final ArrayList<World.Corpse> corpses = new ArrayList<World.Corpse>();
    final ArrayList<SurvivorBases.Base> bases = new ArrayList<SurvivorBases.Base>();
    final ArrayList<World.Animal> animals = new ArrayList<World.Animal>();
    final ArrayList<float[]> policeDrones = new ArrayList<float[]>(), noiseRings = new ArrayList<float[]>(), medkits = new ArrayList<float[]>(),
            crashes = new ArrayList<float[]>(), boats = new ArrayList<float[]>(), barriers = new ArrayList<float[]>(),
            mines = new ArrayList<float[]>(), flares = new ArrayList<float[]>();
    final ArrayList<Dispatch.Callout> callouts = new ArrayList<Dispatch.Callout>();
    final ArrayList<Dispatch.SafeZone> zones = new ArrayList<Dispatch.SafeZone>();
    final ArrayList<Dispatch.Incident> incidents = new ArrayList<Dispatch.Incident>();
    final ArrayList<Dispatch.Convoy> convoys = new ArrayList<Dispatch.Convoy>();

    private static <T> void copy(ArrayList<T> to, java.util.List<T> from) {
        to.clear();
        to.addAll(from);
    }

    private World takenFrom;
    private int takenAt;

    /** ((1.9) Lets go of the world it copied from, and all of it, when a new game starts loading. */
    void forget() {
        takenFrom = null;
        entities.clear();
        overwatch.clear();
        vehicles.clear();
        birds.clear();
        pickups.clear();
        infection.clear();
        holdouts.clear();
        grenades.clear();
        explosions.clear();
        drones.clear();
        corpses.clear();
        bases.clear();
        animals.clear();
        policeDrones.clear();
        noiseRings.clear();
        medkits.clear();
        crashes.clear();
        boats.clear();
        barriers.clear();
        mines.clear();
        flares.clear();
        callouts.clear();
        zones.clear();
        incidents.clear();
        convoys.clear();
    }

    void take(World w) {
        // ((1.0) Only when a step has run since the last copy: on a 120 Hz screen four frames in five drew between the
        // same two steps and copied twenty-five lists (tens of thousands of people) for nothing. Something the player
        // adds between steps shows from the next step, a thirtieth of a second on.)
        if (w == takenFrom && w.lodFrame == takenAt && !w.listsTouched) return;
        takenFrom = w;
        takenAt = w.lodFrame;
        w.listsTouched = false;
        copy(entities, w.entities);
        copy(overwatch, w.overwatch);
        copy(vehicles, w.fleet.vehicles);
        copy(birds, w.birds);
        copy(pickups, w.pickups);
        copy(infection, w.infection);
        copy(holdouts, w.holdouts);
        copy(grenades, w.grenades);
        copy(explosions, w.explosions);
        copy(drones, w.drones);
        copy(corpses, w.corpses);
        copy(bases, w.bases);
        copy(animals, w.animals);
        copy(policeDrones, w.policeDrones);
        copy(noiseRings, w.noiseRings);
        copy(medkits, w.medkits);
        copy(crashes, w.crashes);
        copy(boats, w.boats);
        copy(barriers, w.barriers);
        copy(mines, w.mines);
        copy(flares, w.flares);
        copy(callouts, w.dispatch.callouts);
        copy(zones, w.dispatch.zones);
        copy(incidents, w.dispatch.incidents);
        copy(convoys, w.dispatch.convoys);
    }
}
