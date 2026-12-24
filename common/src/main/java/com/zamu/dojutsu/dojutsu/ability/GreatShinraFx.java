package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.dojutsu.EyeFx;
import com.zamu.dojutsu.dojutsu.EyeModels;
import com.zamu.dojutsu.entity.CasterPose;
import com.zamu.dojutsu.entity.JutsuVisual;
import com.zamu.dojutsu.entity.ShellLook;
import com.zamu.dojutsu.entity.WaveGrowth;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Lo que se ve del Shinra Tensei del Rinne-Sharingan (DJT-503, ficha 3.53): un destello alrededor de quien lanza, que se eleva con los
 * brazos en cruz; una esfera blanca que crece hasta donde llega el golpe, y un anillo de polvo por el suelo que tarda en irse.
 * Nada llena la pantalla, y el destello es uno solo.
 */
final class GreatShinraFx {

    static final int WAVE_TICKS = 12;
    private static final int SHELL_TICKS = 25;
    private static final int FLASH_TICKS = 4;
    private static final float FLASH_RADIUS = 1.7F;
    private static final int DUST_FROM = 3;
    private static final int DUST_THICK = 30;
    private static final int DUST_TICKS = 60;
    private static final ShellLook WHITE = new ShellLook(0xFFFFFF, 0.65F, 0.12F, SHELL_TICKS - WAVE_TICKS, 0);
    private static final ShellLook FLASH = new ShellLook(0xFFFFFF, 0.9F, 0.45F, FLASH_TICKS, 0);
    private static final DustParticleOptions OCHRE = EyeFx.dust(0xB79B6C, 4.0F);
    private static final DustParticleOptions BROWN = EyeFx.dust(0x8C7347, 3.0F);

    private GreatShinraFx() {
    }

    static void draw(ServerLevel level, ServerPlayer caster, Vec3 centre, double radius) {
        JutsuVisual shell = shell(level, caster, centre, (float) radius, SHELL_TICKS, WHITE);
        shell.growAs(new WaveGrowth(0.1F, WAVE_TICKS));
        shell.pose(caster, CasterPose.CROSS, SHELL_TICKS);
        shell.show();
        shell(level, caster, centre, FLASH_RADIUS, FLASH_TICKS, FLASH).show();
        Vec3 feet = caster.position();
        EyeFx.overTicks(level, caster, DUST_TICKS, tick -> drawDust(level, feet, radius, tick));
        level.playSound(null, centre.x, centre.y, centre.z, SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.PLAYERS, 3.0F, 0.5F);
    }

    private static JutsuVisual shell(ServerLevel level, ServerPlayer caster, Vec3 centre, float radius, int ticks, ShellLook look) {
        JutsuVisual shell = JutsuVisual.create(level, EyeModels.of("gravity_shell"), radius, ShinraTenseiAbility.STILL, ticks, false, 0, 0,
                centre, 0.0F, caster);
        shell.shell(look);
        return shell;
    }

    private static void drawDust(ServerLevel level, Vec3 feet, double radius, int tick) {
        boolean growing = tick <= WAVE_TICKS;
        double reach = radius * Math.min(1.0D, (double) tick / WAVE_TICKS);
        if (growing) {
            int chips = (int) (8 + reach * 5);
            for (int i = 0; i < chips; i++) {
                Vec3 out = ShinraTenseiAbility.direction(Math.PI * 2.0D * i / chips);
                EyeFx.groundChip(level, feet.add(out.scale(reach)), out.add(0.0D, 0.9D, 0.0D));
            }
        }
        if (tick < DUST_FROM) {
            return;
        }
        int puffs = tick <= DUST_THICK ? 30 : 30 * (DUST_TICKS - tick) / (DUST_TICKS - DUST_THICK);
        for (int i = 0; i < puffs; i++) {
            Vec3 out = ShinraTenseiAbility.direction(level.random.nextDouble() * Math.PI * 2.0D);
            Vec3 at = feet.add(out.scale(reach * (0.85D + level.random.nextDouble() * 0.2D))).add(0.0D, level.random.nextDouble() * 2.4D, 0.0D);
            EyeFx.show(level, i % 4 == 0 ? ParticleTypes.POOF : i % 2 == 0 ? OCHRE : BROWN, at, out.scale(growing ? 0.3D : 0.05D));
        }
    }
}
