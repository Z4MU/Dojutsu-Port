package com.zamu.dojutsu.jutsu.effect;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.zamu.dojutsu.entity.ProjectileGrowth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** A quien toca un proyectil de hielo (DJT-412). Quien lanza esta en 0, 0 mirando a +z, con los ojos a 1.6. */
class TouchShapeTest {

    private static final TouchShape BLIZZARD = new TouchShape(1.3D, 1.3D, 2.1D, 0.0D, 0.3D, 2.4D, false, false, 0.0F, 0.0D);
    private static final TouchShape FROZEN_WASTE = new TouchShape(1.0D, 1.0D, 1.0D, 2.0D, 0.3D, 0.0D, true, true, 0.0F, 0.0D);
    private static final ProjectileGrowth GROWTH = new ProjectileGrowth(4.0F, 13, 4);
    private static final TrailModel SPIKES = new TrailModel(2.4F, 3, 2, 3, 0.5F, 3.5F, 200);
    private static final Vec3 NORTH = new Vec3(0.0D, 0.0D, 1.0D);
    private static final Vec3 EYE = new Vec3(0.0D, 1.6D, 0.0D);

    /** Como un husk o un jugador. */
    private static AABB person(double x, double z) {
        return new AABB(x - 0.3D, 0.0D, z - 0.3D, x + 0.3D, 1.95D, z + 0.3D);
    }

    private static AABB cow(double x, double z) {
        return new AABB(x - 0.45D, 0.0D, z - 0.45D, x + 0.45D, 1.4D, z + 0.45D);
    }

    /** En que tick lo alcanza la rafaga, o -1. */
    private static int blizzardTick(AABB target) {
        for (int age = 0; age <= 30; age++) {
            TouchShape.Step step = new TouchShape.Step(new Vec3(0.0D, 1.5D, 0.36D * age), NORTH, GROWTH.at(age) / GROWTH.to(), 0.36D * age);
            if (TouchShape.isAhead(EYE, NORTH, target) && BLIZZARD.touches(step, target)) {
                return age;
            }
        }
        return -1;
    }

    private static boolean frozenWasteTouches(AABB target) {
        for (int age = 0; age < 13; age++) {
            double z = 1.0D + 0.36D * age;
            TouchShape.Step step = new TouchShape.Step(new Vec3(0.0D, 0.0D, z), NORTH, SPIKES.size(z, 2, true), z);
            if (TouchShape.isAhead(EYE, NORTH, target) && FROZEN_WASTE.touches(step, target)) {
                return true;
            }
        }
        return false;
    }

    @Test
    void blizzardHitsTheOneAimedAtAndNotTheNearerOneBeside() {
        assertTrue(blizzardTick(person(0.0D, 8.0D)) > 0);
        assertTrue(blizzardTick(person(3.0D, 4.0D)) < 0);
    }

    @Test
    void blizzardIsNotSpentByAnAnimalBesideOrBehind() {
        for (AABB pet : new AABB[] {cow(1.0D, 0.0D), cow(-1.0D, 0.3D), cow(0.0D, -0.8D), cow(1.0D, -1.0D), cow(2.0D, 1.0D)}) {
            assertTrue(blizzardTick(pet) < 0, pet.toString());
        }
    }

    @Test
    void blizzardReachesSomeonePointBlankAndAtTheEndOfItsFlight() {
        assertTrue(blizzardTick(person(0.0D, 1.0D)) >= 0);
        assertTrue(blizzardTick(person(0.0D, 12.0D)) > 0);
        assertTrue(blizzardTick(person(0.0D, 13.5D)) < 0);
    }

    @Test
    void theBurstReachesWhatIsSeenAndNoFurther() {
        Vec3 at = new Vec3(0.0D, 1.0D, 8.0D);
        assertTrue(BLIZZARD.bursts(at, person(2.5D, 8.0D)));
        assertFalse(BLIZZARD.bursts(at, person(3.5D, 8.0D)));
        assertFalse(FROZEN_WASTE.bursts(at, person(0.0D, 8.0D)));
    }

    @Test
    void frozenWasteHitsWhoIsOnThePathOnly() {
        assertTrue(frozenWasteTouches(person(0.0D, 1.5D)));
        assertTrue(frozenWasteTouches(person(0.0D, 5.0D)));
        assertTrue(frozenWasteTouches(person(1.2D, 5.0D)));
        assertFalse(frozenWasteTouches(person(2.0D, 3.0D)));
        assertFalse(frozenWasteTouches(person(0.0D, 7.5D)));
        assertFalse(frozenWasteTouches(cow(1.5D, 0.0D)));
        assertFalse(frozenWasteTouches(cow(0.0D, -1.0D)));
    }

    @Test
    void frozenWasteDoesNotReachWhoIsWellAboveOrBelow() {
        TouchShape.Step step = new TouchShape.Step(Vec3.ZERO, NORTH, 1.0D, 1.0D);
        AABB person = person(0.0D, 0.0D);
        assertTrue(FROZEN_WASTE.touches(step, person.move(0.0D, 2.2D, 0.0D)));
        assertFalse(FROZEN_WASTE.touches(step, person.move(0.0D, 2.5D, 0.0D)));
        assertFalse(FROZEN_WASTE.touches(step, person.move(0.0D, -2.5D, 0.0D)));
    }

    @Test
    void theTailHitsButNeverStartsBehindTheCaster() {
        TouchShape wave = new TouchShape(0.3D, 0.5D, 4.0D, 0.0D, 0.3D, 0.0D, false, true, 0.0F, 0.0D);
        AABB target = person(0.0D, 3.0D);
        Vec3 far = new Vec3(0.0D, 1.5D, 6.0D);
        assertTrue(wave.touches(new TouchShape.Step(far, NORTH, 1.0D, 6.0D), target));
        assertFalse(wave.touches(new TouchShape.Step(far, NORTH, 1.0D, 1.0D), target));
    }

    @Test
    void nobodySlipsBetweenTwoTicksOfTheFastOnes() {
        TouchShape rock = new TouchShape(0.9D, 0.9D, 0.9D, 0.0D, 0.3D, 0.0D, false, true, 0.0F, 0.0D);
        for (double z = 2.0D; z < 6.0D; z += 0.05D) {
            AABB target = person(0.0D, z);
            boolean hit = false;
            for (int age = 0; age < 8; age++) {
                hit |= rock.touches(new TouchShape.Step(new Vec3(0.0D, 1.5D, 1.2D * age), NORTH, 1.0D, 1.2D * age), target);
            }
            assertTrue(hit, "z=" + z);
        }
    }

    @Test
    void aBiggerAimStillNeedsTheJson() {
        assertTrue(TouchShape.parse(new JsonObject()).isEmpty());
    }
}
