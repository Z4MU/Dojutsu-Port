package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.dojutsu.EyeFx;
import com.zamu.dojutsu.dojutsu.EyeModels;
import com.zamu.dojutsu.entity.CasterPose;
import com.zamu.dojutsu.entity.JutsuVisual;
import com.zamu.dojutsu.entity.RockSwarm;
import com.zamu.dojutsu.entity.ShellLook;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Lo que se ve de Chibaku Tensei (DJT-507, ficha 3.56): una bolita negra sale de las manos y sube; con un destello, el suelo se agrieta
 * y suben rocas; la bola se cierra por losas, se agrieta y revienta. <b>No pone ni quita un solo bloque.</b>
 *
 * <p>Como mucho tres dibujos a la vez. Los tiempos los manda {@link ChibakuPrison}.
 */
final class ChibakuFx {

    /** Radio de la bola, en bloques: el 7x7x7 del datapack. */
    static final double RADIUS = 3.5D;
    /** Las manos juntas, antes de soltar la bolita. */
    static final int CLASP_TICKS = 6;
    private static final int FLY_TICKS = 8;
    private static final int FLASH_TICKS = 5;
    private static final int RAISE_TICKS = 30;
    private static final float CORE_SIZE = 1.5F;
    private static final float CORE_IN_HAND = 0.12F;
    private static final int RISING_ROCKS = 26;
    private static final int BURST_ROCKS = 24;
    private static final int BURST_TICKS = 40;
    private static final float CRACK_RADIUS = 7.0F;
    /** Los fotogramas de la bola: cinco de montaje y el ultimo, agrietada. */
    private static final int CLOSED_FRAME = 4;
    private static final int CRACKED_FRAME = 5;
    private static final ShellLook FLASH = new ShellLook(0xFFFFFF, 0.9F, 0.4F, FLASH_TICKS, 0);
    private static final ShellLook HALO = new ShellLook(0xFFDF8A, 0.55F, 0.0F, 10, 0);
    private static final DustParticleOptions OCHRE = EyeFx.dust(0xB79B6C, 4.0F);
    private static final DustParticleOptions BROWN = EyeFx.dust(0x7D6A4B, 3.0F);
    private static final BlockParticleOption CHIPS = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_MUD.defaultBlockState());

    private final ServerLevel level;
    private final Vec3 centre;
    private final Vec3 ground;
    private JutsuVisual core;
    private JutsuVisual rocks;
    private JutsuVisual ball;
    private JutsuVisual halo;

    ChibakuFx(ServerLevel level, Vec3 centre, Vec3 ground) {
        this.level = level;
        this.centre = centre;
        this.ground = ground;
    }

    Vec3 centre() {
        return centre;
    }

    /** La bolita nace entre las palmas y sube. */
    void clasp(ServerPlayer caster, int lifetime) {
        Vec3 hands = caster.getEyePosition().add(caster.getLookAngle().scale(0.75D)).add(0.0D, -0.3D, 0.0D);
        core = visual("chibaku_core", CORE_SIZE, lifetime, centre);
        core.wheel(0.0F);
        core.showFrame(0);
        core.travelFrom(hands.subtract(centre), CORE_IN_HAND, CLASP_TICKS, FLY_TICKS);
        core.pose(caster, CasterPose.CLASP, CLASP_TICKS);
        core.show();
    }

    /** El unico destello, y el suelo que se agrieta. */
    void rise(ServerPlayer caster, int riseTicks, int lifetime) {
        core.showFrame(1);
        JutsuVisual flash = visual("gravity_shell", 2.2F, FLASH_TICKS, centre);
        flash.shell(FLASH);
        flash.show();
        rocks = visual("chibaku_rocks", 1.0F, lifetime, ground);
        rocks.rocks(new RockSwarm(true, RISING_ROCKS, 6.0F, (float) (centre.y - ground.y), riseTicks));
        rocks.crackGround(CRACK_RADIUS);
        rocks.pose(caster, CasterPose.RAISE, RAISE_TICKS);
        rocks.show();
        sound(ground, SoundEvents.MACE_SMASH_GROUND_HEAVY, 2.0F, 0.6F);
    }

    /** Terreno que salta donde se esta arrancando. */
    void tearGround(int tick) {
        for (int i = 0; i < 12; i++) {
            Vec3 out = ShinraTenseiAbility.direction(level.random.nextDouble() * Math.PI * 2.0D).scale(Math.sqrt(level.random.nextDouble()) * 6.0D);
            EyeFx.groundChip(level, ground.add(out), new Vec3(0.0D, 1.2D, 0.0D));
            if (i < 4) {
                EyeFx.show(level, i % 2 == 0 ? OCHRE : BROWN, ground.add(out).add(0.0D, 0.3D + level.random.nextDouble(), 0.0D), new Vec3(0.0D, 0.15D, 0.0D));
            }
        }
        if (tick % 8 == 0) {
            sound(ground, SoundEvents.ROOTED_DIRT_BREAK, 2.0F, 0.6F);
        }
    }

    /** Llegan mas losas: {@code stage} va de 0 a 3. */
    void grow(int stage, int lifetime) {
        if (ball == null) {
            ball = visual("chibaku_ball", 1.0F, lifetime, centre);
            ball.useWorldLight();
            ball.showFrame(0);
            ball.show();
        }
        ball.showFrame(stage);
        puff(10, 0.05D);
        sound(centre, SoundEvents.DEEPSLATE_PLACE, 3.0F, 0.5F);
    }

    /** Se cierra de golpe, con mucho polvo. */
    void close(int lifetime) {
        ball.showFrame(CLOSED_FRAME);
        core.discard();
        halo = visual("gravity_shell", (float) RADIUS + 1.1F, lifetime, centre);
        halo.shell(HALO);
        halo.show();
        puff(70, 0.18D);
        smoke(45);
        sound(centre, SoundEvents.MACE_SMASH_GROUND_HEAVY, 4.0F, 0.5F);
    }

    /** Mientras esta cerrada caen piedrecillas por debajo. */
    void crumble() {
        Vec3 out = ShinraTenseiAbility.direction(level.random.nextDouble() * Math.PI * 2.0D).scale(level.random.nextDouble() * 2.6D);
        EyeFx.show(level, CHIPS, centre.add(out).add(0.0D, -RADIUS, 0.0D));
    }

    void crack() {
        ball.showFrame(CRACKED_FRAME);
        sound(centre, SoundEvents.DEEPSLATE_BREAK, 4.0F, 0.5F);
    }

    /** Un golpe contra la roca, desde dentro o desde fuera. */
    void knock(Vec3 at) {
        for (int i = 0; i < 8; i++) {
            EyeFx.show(level, CHIPS, EyeFx.near(level, at, 0.4D, 0.4D));
        }
        sound(at, SoundEvents.DEEPSLATE_HIT, 1.5F, 0.6F);
    }

    /** Revienta por partes. Si aun no se habia formado, solo se apaga. */
    void burst() {
        boolean formed = ball != null;
        end();
        if (rocks != null) {
            rocks.wither(20); // las grietas del suelo se borran solas
        }
        if (!formed) {
            return;
        }
        JutsuVisual out = visual("chibaku_rocks", 1.0F, BURST_TICKS, centre);
        out.rocks(new RockSwarm(false, BURST_ROCKS, (float) RADIUS, (float) (centre.y - ground.y) + 6.0F, BURST_TICKS));
        out.show();
        puff(60, 0.25D);
        smoke(30);
        sound(centre, SoundEvents.GENERIC_EXPLODE.value(), 3.0F, 0.6F);
    }

    /** Lo retira todo menos las grietas del suelo, que se borran solas. */
    private void end() {
        for (Entity visual : new Entity[] {core, ball, halo}) {
            if (visual != null) {
                visual.discard();
            }
        }
    }

    private void puff(int count, double speed) {
        for (int i = 0; i < count; i++) {
            double up = level.random.nextDouble() * 2.0D - 1.0D;
            Vec3 out = ShinraTenseiAbility.direction(level.random.nextDouble() * Math.PI * 2.0D).scale(Math.sqrt(1.0D - up * up)).add(0.0D, up, 0.0D);
            EyeFx.show(level, i % 3 == 0 ? CHIPS : i % 3 == 1 ? OCHRE : BROWN, centre.add(out.scale(RADIUS + 0.4D)), out.scale(speed));
        }
    }

    /** El polvo gordo del cierre y del final. */
    private void smoke(int count) {
        for (int i = 0; i < count; i++) {
            double up = 1.0D - 2.0D * (i + 0.5D) / count;
            Vec3 out = ShinraTenseiAbility.direction(i * 2.4D).scale(Math.sqrt(1.0D - up * up)).add(0.0D, up, 0.0D);
            EyeFx.show(level, i % 3 == 0 ? ParticleTypes.CLOUD : ParticleTypes.POOF, centre.add(out.scale(RADIUS + 0.7D)), out.scale(0.12D));
        }
    }

    private JutsuVisual visual(String model, float size, int lifetime, Vec3 at) {
        return JutsuVisual.create(level, EyeModels.of(model), size, ShinraTenseiAbility.STILL, lifetime, false, 0, 0, at, 0.0F, null);
    }

    private void sound(Vec3 at, net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }
}
