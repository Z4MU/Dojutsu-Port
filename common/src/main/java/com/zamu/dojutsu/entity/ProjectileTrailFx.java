package com.zamu.dojutsu.entity;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Las particulas de cada {@link ProjectileTrail} (F11/DJT-241).
 *
 * <ul>
 *   <li><b>Estela:</b> la emite <b>cada cliente</b> desde el tick de la entidad. El datapack lo hacia en el
 *       servidor con {@code particle ... force}, que en un mod seria un paquete por tick y proyectil.</li>
 *   <li><b>Estallido:</b> lo emite el <b>servidor</b> al impactar, porque el cliente no se entera del impacto:
 *       solo ve que la entidad desaparece.</li>
 * </ul>
 *
 * <p><b>Sonidos (DJT-242).</b> El datapack no tenia ninguno para el fuego (su resource pack trae viento, rayo,
 * tierra y madera, pero no fuego). Todos son de vanilla: lanzar, crepitar en vuelo pegado a la bala, estallar,
 * apagarse en el agua y apagarse al agotarse en el aire.
 */
public final class ProjectileTrailFx {

    // Colores del datapack (fire_bullet/run.mcfunction). Se crean al usarse, no en un inicializador estatico.
    private static final Vector3f FIRE_DEEP = new Vector3f(1.0F, 0.4F, 0.08F);
    private static final Vector3f FIRE_LIGHT = new Vector3f(1.0F, 0.6F, 0.2F);
    // Rojo puro del polvo de fire_dragon_flame_bullet/run.mcfunction (DJT-250).
    private static final Vector3f DRAGON_RED = new Vector3f(1.0F, 0.0F, 0.0F);

    /** Polvo de roca, el gris pardo del modelo de Rock Gun (DJT-270). */
    private static final Vector3f ROCK_DUST = new Vector3f(0.53F, 0.48F, 0.42F);

    /**
     * Lo que se apartan del eje las gotas de {@link ProjectileTrail#WATER}, en bloques (DJT-280). El chorro es tan fino
     * que, pegadas a el, quien lanza las veria todas en la mira; abiertas, forman un anillo a su alrededor.
     */
    private static final double WATER_WAKE_RADIUS = 0.35D;

    /** El de su estela, mas claro que la roca (DJT-270). */
    private static final Vector3f ROCK_TRAIL_DUST = new Vector3f(0.74F, 0.70F, 0.64F);

    /** Radio minimo del tubo de {@link ProjectileTrail#EARTH}: recien salida, la roca es mas pequena que esto. */
    private static final double EARTH_TRAIL_RADIUS = 0.6D;

    /** Puntos de la corona de cascotes al lanzar la roca (DJT-310). */
    private static final int EARTH_MUZZLE = 12;

    /** Llamas del anillo de salida de {@link ProjectileTrail#DRAGON_FIRE}. */
    private static final int RING_FLAMES = 16;

    /**
     * A cuantos bloques por delante de los ojos sale el fogonazo de {@link ProjectileTrail#DRAGON_FIRE}: donde la
     * bala empieza a formarse (DJT-243, tick 2 a velocidad 1.2). Mas cerca, las particulas se ven enormes y tapan
     * la vista (prueba en partida de DJT-250).
     */
    private static final double MUZZLE_DISTANCE = 2.5D;

    /** Llamas de la corona de ese fogonazo. */
    private static final int MUZZLE_FLAMES = 10;

    /** Radio minimo del tubo de {@link ProjectileTrail#DRAGON_FIRE}: sus modelos llevan melena, mas ancha que la caja. */
    private static final double DRAGON_TRAIL_RADIUS = 0.9D;

    /** Copos por tick de {@link ProjectileTrail#WIND}. */
    private static final int WIND_FLAKES = 8;

    /** Menos que {@link #TRAIL_EYE_CLEARANCE}: la ventisca es lenta, y con aquella tardaria siete ticks en verse. */
    private static final double SNOW_EYE_CLEARANCE = 1.5D;

    private ProjectileTrailFx() {
    }

    /**
     * Rastro de un tick de vuelo, repartido a lo largo del segmento recorrido para que salga continuo aunque
     * el proyectil avance un bloque por tick. Solo pinta algo en el cliente; en el servidor no hace nada.
     *
     * @param from centro del proyectil al empezar el tick
     * @param to   centro al acabarlo
     * @param radius medio lado de su caja ahora mismo: hay proyectiles que crecen (DJT-302)
     * @param density de 0 a 1, cuanta suelta; la miran {@link ProjectileTrail#WIND} (DJT-330) y {@link ProjectileTrail#SNOW}
     */
    public static void emitTrail(Level level, ProjectileTrail trail, Vec3 from, Vec3 to, double radius,
            float density, RandomSource random) {
        if (!level.isClientSide || trail == ProjectileTrail.NONE) {
            return;
        }
        if (trail == ProjectileTrail.FIRE) {
            // El datapack soltaba 120 particulas por tick (20 + 100). Aqui bastan menos porque se reparten por
            // el segmento en vez de amontonarse en un punto.
            scatter(level, new DustParticleOptions(FIRE_DEEP, 1.0F), from, to, 6, radius, random);
            scatter(level, new DustParticleOptions(FIRE_LIGHT, 0.5F), from, to, 10, radius, random);
            scatter(level, ParticleTypes.FLAME, from, to, 2, radius, random);
            openSmoke(level, from, to, radius, 0.02D, random);
        } else if (trail == ProjectileTrail.DRAGON_FIRE) {
            // Nada pegado a los ojos de un jugador (DJT-252): con polvo de tamano 1.2 y tanta dispersion, en los
            // primeros ticks la estela nacia a menos de un bloque de la camara de quien lanza y cada particula se
            // veia como un cuadrado de medio metro, tapando un tercio de la pantalla.
            if (nearAnyEye(level, from, TRAIL_EYE_CLEARANCE)) {
                return;
            }
            double tube = Math.max(DRAGON_TRAIL_RADIUS, radius);
            // Mas ancha que la de la Bala de fuego (la bola mide 1 bloque y las puas llegan mas lejos), con el rojo
            // puro del datapack donde aquella llevaba el naranja claro.
            scatter(level, new DustParticleOptions(FIRE_DEEP, 1.2F), from, to, 8, tube, random);
            scatter(level, new DustParticleOptions(DRAGON_RED, 0.6F), from, to, 12, tube, random);
            scatter(level, ParticleTypes.FLAME, from, to, 4, tube, random);
            scatter(level, ParticleTypes.CRIT, from, to, 1, tube, random);
            // El datapack soltaba 10 gotas de lava por tick: a esa cuenta llueve lava. Una basta para que se lea.
            scatter(level, ParticleTypes.LAVA, from, to, 1, tube, random);
            // Humo pequeno: el grande, uno por tick, formaba cuadros negros que tapaban el modelo (prueba de DJT-250).
            openSmoke(level, from, to, radius, 0.03D, random);
        } else if (trail == ProjectileTrail.EARTH) {
            // El datapack soltaba 10 trozos por tick, pero el juego los oscurece y a quien lanza le tapaban la roca
            // (prueba en partida de DJT-270): 3, por detras de ella y apartados, y polvo claro para que se lea.
            Vec3 back = to.subtract(from).normalize().scale(-radius);
            Vec3 start = from.add(back);
            if (nearAnyEye(level, start, TRAIL_EYE_CLEARANCE)) {
                return;
            }
            double tube = Math.max(EARTH_TRAIL_RADIUS, radius * 1.4D);
            scatter(level, rubble(), start, to.add(back), 3, tube, random);
            scatter(level, new DustParticleOptions(ROCK_TRAIL_DUST, 0.8F), start, to.add(back), 6, tube, random);
        } else if (trail == ProjectileTrail.WATER) {
            if (nearAnyEye(level, from, TRAIL_EYE_CLEARANCE)) {
                return; // pegadas a la camara de quien lanza, unas gotas tapan media pantalla (DJT-252)
            }
            // El datapack soltaba 150 "dolphin" por tick en un punto; repartidas por el tramo bastan unas pocas.
            // La espuma son trozos de bola de nieve: el polvo (dust) varia cada canal de color por su cuenta y un
            // blanco azulado salia verdoso o rosado (prueba en partida).
            double wake = Math.max(radius, WATER_WAKE_RADIUS);
            scatter(level, ParticleTypes.DOLPHIN, from, to, 10, wake, random);
            scatter(level, ParticleTypes.SPLASH, from, to, 8, wake, random);
            scatter(level, ParticleTypes.ITEM_SNOWBALL, from, to, 5, wake, random);
        } else if (trail == ProjectileTrail.WIND) {
            if (nearAnyEye(level, from, TRAIL_EYE_CLEARANCE)) {
                return;
            }
            // Del borde y a la altura del disco, no del centro: se leen como lo que cortan las aspas. Copos y no polvo
            // (dust), que varia cada canal de color por su cuenta y sacaba el blanco verdoso o rosado.
            for (int i = 0; i < Math.round(WIND_FLAKES * density); i++) {
                double angle = random.nextDouble() * Math.PI * 2.0D;
                Vec3 at = from.lerp(to, random.nextDouble())
                        .add(Math.cos(angle) * radius, (random.nextDouble() - 0.5D) * 0.2D, Math.sin(angle) * radius);
                level.addParticle(i % 3 == 0 ? ParticleTypes.ITEM_SNOWBALL : ParticleTypes.SNOWFLAKE,
                        at.x, at.y, at.z, 0.0D, 0.0D, 0.0D);
            }
        } else if (trail == ProjectileTrail.SNOW) {
            if (nearAnyEye(level, from, SNOW_EYE_CLEARANCE)) {
                return;
            }
            scatter(level, ParticleTypes.SNOWFLAKE, from, to, Math.round(5 * density), radius, random);
            scatter(level, ParticleTypes.ITEM_SNOWBALL, from, to, Math.round(12 * density), radius, random);
        }
    }

    /**
     * Estallido al impactar, con su sonido. Lo llama el servidor; los clientes lo reciben como siempre.
     *
     * @param size 1 para una bala; una ola abre el estallido a su medida (DJT-301)
     */
    public static void burst(ServerLevel level, ProjectileTrail trail, Vec3 at, double size) {
        if (trail == ProjectileTrail.FIRE) {
            level.sendParticles(ParticleTypes.FLAME,
                    at.x, at.y, at.z, (int) (40 * size), 0.35D * size, 0.35D * size, 0.35D * size, 0.08D);
            level.sendParticles(new DustParticleOptions(FIRE_DEEP, 1.5F),
                    at.x, at.y, at.z, (int) (20 * size), 0.5D * size, 0.5D * size, 0.5D * size, 0.0D);
            level.sendParticles(ParticleTypes.LAVA,
                    at.x, at.y, at.z, (int) (6 * size), 0.2D * size, 0.2D * size, 0.2D * size, 0.0D);
            level.sendParticles(ParticleTypes.LARGE_SMOKE,
                    at.x, at.y, at.z, (int) (10 * size), 0.3D * size, 0.3D * size, 0.3D * size, 0.02D);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS,
                    1.0F, 0.9F + level.random.nextFloat() * 0.2F);
        } else if (trail == ProjectileTrail.DRAGON_FIRE) {
            // El "boom" de la lamina: el doble de llamas, salpicadura de lava y el sonido de una explosion pequena
            // (sin romper bloques: el datapack no lo hacia).
            level.sendParticles(ParticleTypes.FLAME,
                    at.x, at.y, at.z, (int) (80 * size), 0.6D * size, 0.6D * size, 0.6D * size, 0.12D);
            level.sendParticles(new DustParticleOptions(FIRE_DEEP, 2.0F),
                    at.x, at.y, at.z, (int) (30 * size), 0.8D * size, 0.8D * size, 0.8D * size, 0.0D);
            level.sendParticles(new DustParticleOptions(DRAGON_RED, 1.0F),
                    at.x, at.y, at.z, (int) (30 * size), 0.6D * size, 0.6D * size, 0.6D * size, 0.0D);
            level.sendParticles(ParticleTypes.LAVA,
                    at.x, at.y, at.z, (int) (14 * size), 0.4D * size, 0.4D * size, 0.4D * size, 0.0D);
            level.sendParticles(ParticleTypes.LARGE_SMOKE,
                    at.x, at.y, at.z, (int) (5 * size), 0.5D * size, 0.5D * size, 0.5D * size, 0.03D);
            level.sendParticles(ParticleTypes.SMOKE,
                    at.x, at.y, at.z, (int) (16 * size), 0.5D * size, 0.5D * size, 0.5D * size, 0.03D);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS,
                    1.0F, 0.7F + level.random.nextFloat() * 0.2F);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS,
                    0.6F, 1.2F + level.random.nextFloat() * 0.2F);
        } else if (trail == ProjectileTrail.EARTH) {
            // Cascotes que saltan y una nube de polvo que se queda un momento (DJT-270).
            level.sendParticles(rubble(),
                    at.x, at.y, at.z, (int) (60 * size), 0.5D * size, 0.4D * size, 0.5D * size, 0.15D);
            level.sendParticles(new DustParticleOptions(ROCK_DUST, 2.5F),
                    at.x, at.y, at.z, (int) (30 * size), 0.8D * size, 0.5D * size, 0.8D * size, 0.0D);
            level.sendParticles(ParticleTypes.POOF,
                    at.x, at.y, at.z, (int) (12 * size), 0.5D * size, 0.3D * size, 0.5D * size, 0.04D);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.STONE_BREAK, SoundSource.PLAYERS,
                    1.5F, 0.6F + level.random.nextFloat() * 0.2F);
        } else if (trail == ProjectileTrail.WATER) {
            splash(level, at, size);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS,
                    0.8F, 1.2F + level.random.nextFloat() * 0.2F);
        } else if (trail == ProjectileTrail.WIND) {
            level.sendParticles(ParticleTypes.POOF,
                    at.x, at.y, at.z, (int) (30 * size), 0.6D * size, 0.4D * size, 0.6D * size, 0.12D);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS,
                    1.5F, 0.6F + level.random.nextFloat() * 0.2F);
        } else if (trail == ProjectileTrail.SNOW) {
            snowfall(level, at, size);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.SNOW_BREAK, SoundSource.PLAYERS,
                    1.5F, 0.7F + level.random.nextFloat() * 0.2F);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS,
                    0.5F, 1.4F + level.random.nextFloat() * 0.2F);
        }
    }

    /** La rafaga se abre y cae como nieve (DJT-403). */
    private static void snowfall(ServerLevel level, Vec3 at, double size) {
        level.sendParticles(ParticleTypes.SNOWFLAKE,
                at.x, at.y + 0.5D, at.z, (int) (50 * size), 1.4D * size, 0.6D * size, 1.4D * size, 0.03D);
        level.sendParticles(ParticleTypes.ITEM_SNOWBALL,
                at.x, at.y + 0.5D, at.z, (int) (60 * size), 1.2D * size, 0.5D * size, 1.2D * size, 0.05D);
    }

    /** Escarcha en los pies de una victima y la nieve que le llega desde donde se abrio la rafaga (DJT-408). */
    public static void frost(ServerLevel level, ProjectileTrail trail, Vec3 from, LivingEntity target) {
        if (trail != ProjectileTrail.SNOW) {
            return;
        }
        double wide = target.getBbWidth() * 0.5D;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()),
                target.getX(), target.getY() + 0.15D, target.getZ(), 16, wide, 0.1D, wide, 0.02D);
        level.sendParticles(ParticleTypes.SNOWFLAKE, target.getX(), target.getY() + target.getBbHeight() * 0.4D, target.getZ(),
                10, wide, target.getBbHeight() * 0.25D, wide, 0.01D);
        Vec3 way = target.getBoundingBox().getCenter().subtract(from);
        for (int i = 0; i < FROST_STREAM; i++) {
            Vec3 at = from.add(way.scale((i + 0.5D) / FROST_STREAM));
            level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, 0, way.x, way.y, way.z, 0.03D);
        }
    }

    private static final int FROST_STREAM = 6;

    /** Salpicadura de agua: gotas que caen, espuma y algo de bruma (DJT-280). */
    private static void splash(ServerLevel level, Vec3 at, double size) {
        level.sendParticles(ParticleTypes.SPLASH,
                at.x, at.y, at.z, (int) (60 * size), 0.4D * size, 0.3D * size, 0.4D * size, 0.2D);
        level.sendParticles(ParticleTypes.ITEM_SNOWBALL,
                at.x, at.y, at.z, (int) (24 * size), 0.35D * size, 0.35D * size, 0.35D * size, 0.1D);
        level.sendParticles(ParticleTypes.CLOUD,
                at.x, at.y, at.z, (int) (10 * size), 0.25D * size, 0.25D * size, 0.25D * size, 0.06D);
    }

    /**
     * Sonido y llamarada de lanzamiento (servidor).
     *
     * @param at   posicion de los ojos de quien lanza
     * @param look direccion de la mirada, normalizada (DJT-243): para colocar efectos en la mano y no en el pecho
     * @param alongGround si sale de los pies a ras de suelo, y no de los ojos
     */
    public static void launch(ServerLevel level, ProjectileTrail trail, Vec3 at, Vec3 look, boolean alongGround) {
        if (trail == ProjectileTrail.EARTH) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.STONE_BREAK, SoundSource.PLAYERS,
                    1.0F, 0.6F + level.random.nextFloat() * 0.1F);
            // El golpe sordo de algo que pesa: con solo la piedra rota parecia que se picaba un bloque (DJT-310).
            level.playSound(null, at.x, at.y, at.z, SoundEvents.IRON_GOLEM_ATTACK, SoundSource.PLAYERS,
                    0.8F, 0.5F + level.random.nextFloat() * 0.1F);
            // Cascotes y polvo en corona donde se forma la roca, abriendose: se ve salir algo antes que ella, y el
            // centro queda libre para no taparla.
            Vec3 muzzle = at.add(look.scale(MUZZLE_DISTANCE));
            for (int i = 0; i < EARTH_MUZZLE; i++) {
                Vec3 out = outward(muzzle, muzzle.add(look), Math.PI * 2.0D * i / EARTH_MUZZLE);
                Vec3 start = muzzle.add(out.scale(EARTH_TRAIL_RADIUS * 1.4D));
                level.sendParticles(rubble(), start.x, start.y, start.z, 1, 0.1D, 0.1D, 0.1D, 0.0D);
                level.sendParticles(new DustParticleOptions(ROCK_TRAIL_DUST, 1.0F), start.x, start.y, start.z, 2,
                        0.12D, 0.12D, 0.12D, 0.0D);
            }
        } else if (trail == ProjectileTrail.FIRE) {
            // El disparo del blaze: el sonido de bola de fuego que cualquier jugador reconoce. Algo mas agudo para
            // distinguirlo de un blaze de verdad.
            level.playSound(null, at.x, at.y, at.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS,
                    1.0F, 1.1F + level.random.nextFloat() * 0.2F);
        } else if (trail == ProjectileTrail.DRAGON_FIRE) {
            // Mas grave que la Bala de fuego, con el disparo del dragon del End debajo: el "rugido" de la lamina.
            level.playSound(null, at.x, at.y, at.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS,
                    1.0F, 0.75F + level.random.nextFloat() * 0.1F);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.ENDER_DRAGON_SHOOT, SoundSource.PLAYERS,
                    0.7F, 1.1F + level.random.nextFloat() * 0.2F);
            // Llamarada de salida, en dos piezas y ninguna a menos de 1.5 bloques de la camara. En la prueba en
            // partida, el anillo a la altura del pecho y su polvo rojo se veian enormes y tapaban la vista al mirar
            // hacia abajo.
            // 1) Un anillo que nace en los pies y barre el suelo hacia fuera.
            double feet = at.y - 1.5D;
            for (int i = 0; i < RING_FLAMES; i++) {
                double angle = Math.PI * 2.0D * i / RING_FLAMES;
                double dx = Math.cos(angle);
                double dz = Math.sin(angle);
                // count 0: Minecraft toma los tres valores siguientes como direccion y el ultimo como velocidad
                level.sendParticles(ParticleTypes.FLAME, at.x + dx * 0.6D, feet, at.z + dz * 0.6D, 0,
                        dx, 0.02D, dz, 0.15D);
            }
            // 2) Un fogonazo donde la bala empieza a formarse, empujado en la direccion del tiro (DJT-243 da look).
            Vec3 muzzle = at.add(look.scale(MUZZLE_DISTANCE));
            // En corona y abriendose: en el eje, las llamas seguian al dragon y lo tapaban a quien lanza (DJT-258).
            for (int i = 0; i < MUZZLE_FLAMES; i++) {
                Vec3 out = outward(muzzle, muzzle.add(look), Math.PI * 2.0D * i / MUZZLE_FLAMES);
                Vec3 start = muzzle.add(out.scale(DRAGON_TRAIL_RADIUS));
                Vec3 push = look.add(out);
                level.sendParticles(ParticleTypes.FLAME, start.x, start.y, start.z, 0,
                        push.x, push.y, push.z, 0.1D);
            }
        } else if (trail == ProjectileTrail.WATER) {
            // Agudo: agua a presion, no un chapuzon.
            level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS,
                    0.7F, 1.6F + level.random.nextFloat() * 0.2F);
            if (alongGround) {
                return; // la hoja se ve de sobra, y a la altura de los ojos la espuma quedaba lejos de ella (DJT-281)
            }
            // Un soplo de espuma a cada lado, hacia fuera y hacia delante: quien lanza ve el chorro de punta, y sin esto
            // apenas nota que ha salido. A 2 bloques y separado del eje, no tapa la mira ni se ve enorme.
            for (int i = 0; i < 12; i++) {
                Vec3 out = outward(at, at.add(look), i % 2 == 0 ? 0.0D : Math.PI);
                Vec3 from = at.add(look.scale(2.0D + level.random.nextDouble() * 0.6D))
                        .add(out.scale(0.7D + level.random.nextDouble() * 0.3D))
                        .add(0.0D, (level.random.nextDouble() - 0.6D) * 0.4D, 0.0D);
                Vec3 push = look.scale(0.6D).add(out);
                level.sendParticles(ParticleTypes.CLOUD, from.x, from.y, from.z, 0, push.x, push.y, push.z, 0.1D);
                level.sendParticles(ParticleTypes.SPLASH, from.x, from.y, from.z, 3, 0.15D, 0.15D, 0.15D, 0.0D);
                level.sendParticles(ParticleTypes.ITEM_SNOWBALL, from.x, from.y, from.z, 2, 0.15D, 0.15D, 0.15D, 0.0D);
            }
        } else if (trail == ProjectileTrail.WIND) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.WIND_CHARGE_THROW, SoundSource.PLAYERS,
                    1.0F, 0.6F + level.random.nextFloat() * 0.1F);
        } else if (trail == ProjectileTrail.SNOW) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.POWDER_SNOW_BREAK, SoundSource.PLAYERS,
                    1.5F, 0.5F + level.random.nextFloat() * 0.1F);
        }
    }

    /**
     * Crepitar de vuelo (cliente). Va <b>pegado a la entidad</b>: Minecraft lo mueve con ella y lo corta cuando
     * desaparece, asi que el objetivo la oye acercarse y de que lado viene, y el sonido muere con el impacto.
     */
    public static void flightSound(Level level, ProjectileTrail trail, Entity projectile, RandomSource random) {
        if (!level.isClientSide || !trail.isFire()) {
            return;
        }
        // El fuego de dragon crepita mas grave: la bola es mas grande.
        float pitch = trail == ProjectileTrail.DRAGON_FIRE ? 0.85F : 1.2F;
        level.playLocalSound(projectile, SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS,
                1.2F, pitch + random.nextFloat() * 0.3F);
    }

    /**
     * Se apaga (servidor): contra el agua, con su "fsss" y una nube de vapor; al agotarse en el aire, lo mismo pero
     * bajito, para que no se esfume en silencio.
     *
     * @param water {@code true} si choco con agua, {@code false} si se agoto su vida en vuelo
     */
    public static void fizzle(ServerLevel level, ProjectileTrail trail, Vec3 at, boolean water) {
        if (trail == ProjectileTrail.EARTH) { // una piedra no se apaga: chapotea, o se deshace en el aire
            if (water) {
                // Espuma blanca ademas de gotas: azules sobre el agua, solas no se veian (prueba de DJT-310).
                level.sendParticles(ParticleTypes.SPLASH, at.x, at.y + 0.3D, at.z, 90, 0.7D, 0.2D, 0.7D, 0.2D);
                level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.5D, at.z, 24, 0.5D, 0.4D, 0.5D, 0.06D);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS,
                        1.2F, 0.7F + level.random.nextFloat() * 0.2F);
            } else {
                level.sendParticles(rubble(), at.x, at.y, at.z, 24, 0.4D, 0.2D, 0.4D, 0.05D);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.STONE_BREAK, SoundSource.PLAYERS,
                        0.4F, 0.9F + level.random.nextFloat() * 0.2F);
            }
            return;
        }
        if (trail == ProjectileTrail.WATER) { // no se apaga: se deshace en gotas, y contra el agua, con chapoteo
            splash(level, at, water ? 1.0D : 0.5D);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS,
                    water ? 0.8F : 0.3F, 1.0F + level.random.nextFloat() * 0.2F);
            return;
        }
        if (trail == ProjectileTrail.WIND) { // amaina
            level.sendParticles(ParticleTypes.POOF, at.x, at.y, at.z, 12, 0.5D, 0.2D, 0.5D, 0.04D);
            return;
        }
        if (trail == ProjectileTrail.SNOW) { // cae sin mas
            snowfall(level, at, 0.6D);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.SNOW_BREAK, SoundSource.PLAYERS,
                    0.6F, 0.9F + level.random.nextFloat() * 0.2F);
            return;
        }
        if (!trail.isFire()) {
            return;
        }
        if (water) {
            level.sendParticles(ParticleTypes.CLOUD, at.x, at.y, at.z, 14, 0.4D, 0.3D, 0.4D, 0.03D);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 6, 0.3D, 0.2D, 0.3D, 0.01D);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.0F,
                    0.9F + level.random.nextFloat() * 0.2F);
        } else {
            level.sendParticles(ParticleTypes.SMOKE, at.x, at.y, at.z, 10, 0.2D, 0.2D, 0.2D, 0.01D);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.35F, 1.6F);
        }
    }

    /** Trozos de la terracota que soltaba {@code rock_gun/run.mcfunction}. */
    private static ParticleOptions rubble() {
        return new BlockParticleOption(ParticleTypes.BLOCK, Blocks.LIGHT_GRAY_TERRACOTTA.defaultBlockState());
    }

    /** Bloques alrededor de los ojos de un jugador en los que las estelas de dragon y de tierra no sueltan nada. */
    private static final double TRAIL_EYE_CLEARANCE = 2.5D;

    /** Si el punto esta a menos de {@code radius} de los ojos de algun jugador del nivel (en cliente: los visibles). */
    private static boolean nearAnyEye(Level level, Vec3 at, double radius) {
        double r2 = radius * radius;
        for (Player player : level.players()) {
            if (player.getEyePosition().distanceToSqr(at) < r2) {
                return true;
            }
        }
        return false;
    }

    /** Lo que se aparta el humo del eje de vuelo, en bloques. */
    private static final double SMOKE_OFFSET = 0.9D;

    /**
     * Una voluta de humo de la cola, apartada del eje de vuelo y abriendose hacia fuera (DJT-255). Nacia en el centro,
     * justo en la linea entre quien lanza y su bola, y le tapaba el dibujo. Solo hacia los lados y hacia arriba: a ras
     * de suelo, hacia abajo quedaria enterrada.
     */
    private static void openSmoke(Level level, Vec3 from, Vec3 to, double radius, double rise,
            RandomSource random) {
        double offset = Math.max(SMOKE_OFFSET, radius); // por fuera del proyectil, tambien cuando crece
        Vec3 out = outward(from, to, random.nextDouble() * Math.PI);
        level.addParticle(ParticleTypes.SMOKE, from.x + out.x * offset, from.y + out.y * offset,
                from.z + out.z * offset, out.x * 0.03D, rise + out.y * 0.03D, out.z * 0.03D);
    }

    /**
     * Direccion perpendicular al vuelo.
     *
     * @param angle 0 y pi son los lados; entre ambos, hacia arriba; de pi a 2 pi, hacia abajo
     */
    private static Vec3 outward(Vec3 from, Vec3 to, double angle) {
        Vec3 flight = to.subtract(from);
        Vec3 side = new Vec3(-flight.z, 0.0D, flight.x);
        side = side.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : side.normalize(); // vuelo en vertical
        Vec3 up = flight.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, 1.0D, 0.0D) : side.cross(flight).normalize();
        return side.scale(Math.cos(angle)).add(up.scale(Math.sin(angle) * (up.y < 0.0D ? -1.0D : 1.0D)));
    }

    /**
     * Reparte particulas por el tramo recorrido, en un tubo alrededor del proyectil y no en su eje (DJT-258). En el eje
     * quedaban justo entre quien lanza y su bala, y la tapaban; en el tubo, al alejarse, el modelo se ve por dentro.
     */
    private static void scatter(Level level, ParticleOptions particle, Vec3 from, Vec3 to, int count,
            double radius, RandomSource random) {
        for (int i = 0; i < count; i++) {
            Vec3 at = from.lerp(to, random.nextDouble()).add(outward(from, to, random.nextDouble() * Math.PI * 2.0D)
                    .scale(radius * (1.05D + random.nextDouble() * 0.45D)));
            level.addParticle(particle, at.x, at.y, at.z, 0.0D, 0.0D, 0.0D);
        }
    }
}
