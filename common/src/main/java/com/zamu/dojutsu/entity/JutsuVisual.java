package com.zamu.dojutsu.entity;

import com.zamu.dojutsu.domain.eye.FlameFit;
import com.zamu.dojutsu.domain.susanoo.SusanooReveal;
import com.zamu.dojutsu.registry.ModEntities;
import java.util.function.Consumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Un modelo de jutsu puesto en un sitio durante un momento (F11/DJT-303): el fogonazo de un teletransporte, el efecto de
 * una tecnica de area. Sin fisica, sin colision y sin guardarse con el mundo.
 *
 * <p>Sustituye al {@code ItemDisplay} de vanilla que usaba DJT-239, que sombreaba los modelos y no sabe animarlos ni
 * formarlos poco a poco. Aqui tienen lo mismo que los proyectiles: color exacto, giro, latido y fotogramas.
 */
public class JutsuVisual extends Entity {

    private static final EntityDataAccessor<ItemStack> DATA_MODEL =
            SynchedEntityData.defineId(JutsuVisual.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Float> DATA_SCALE =
            SynchedEntityData.defineId(JutsuVisual.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_LIFETIME =
            SynchedEntityData.defineId(JutsuVisual.class, EntityDataSerializers.INT);
    /** Id de entidad de quien no debe verlo en primera persona, o -1. */
    private static final EntityDataAccessor<Integer> DATA_HIDDEN_FROM =
            SynchedEntityData.defineId(JutsuVisual.class, EntityDataSerializers.INT);
    /** La animacion, en el orden de {@link ProjectileAnimationSpec}. */
    private static final EntityDataAccessor<CompoundTag> DATA_ANIMATION =
            SynchedEntityData.defineId(JutsuVisual.class, EntityDataSerializers.COMPOUND_TAG);

    /** Si se dibuja con la luz del sitio y no a plena luz (F11/DJT-317). */
    private static final EntityDataAccessor<Boolean> DATA_WORLD_LIGHT =
            SynchedEntityData.defineId(JutsuVisual.class, EntityDataSerializers.BOOLEAN);

    private static final double VISIBLE_BLOCKS = 160.0D;
    private static final double SUSANOO_BLOCKS = 96.0D;

    private int endSmoke; // lado servidor
    private int openLight = -1; // lado cliente: la ultima luz con el sitio despejado
    private int witherStart = -1; // edad a la que empezo a menguar
    private ProjectileAnimationSpec animation; // lado cliente: leida una vez del tag
    private CompoundTag susanooTag; // la ultima leida, y lo que decia
    private SusanooLook susanooLook;

    public JutsuVisual(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true; // el modelo es mucho mayor que la entidad
    }

    /**
     * Lo prepara, sin ponerlo aun en el mundo: hay que acabar con {@link #show}. Lo que se cambie despues llega al cliente un
     * tick tarde, y el Kirin se veia un instante en el suelo antes de salir arriba (DJT-339).
     *
     * @param at         donde va el centro del modelo
     * @param yaw        hacia donde mira su nariz, en grados
     * @param grows      si se forma y se encoge solo; un modelo cuyos fotogramas ya lo hacen no lo necesita (DJT-311)
     * @param intro      cuantos fotogramas son de aparicion: una vez al salir y del reves al acabar
     * @param firstFrame desde que fotograma cuenta: un teletransporte tiene otros al llegar (DJT-314)
     * @param hiddenFrom a quien no se le dibuja en primera persona porque aparece encima de el, o {@code null}
     */
    public static JutsuVisual create(Level level, ItemStack model, float scale, ProjectileAnimationSpec animation,
            int lifetimeTicks, boolean grows, int intro, int firstFrame, Vec3 at, float yaw, Entity hiddenFrom) {
        JutsuVisual visual = new JutsuVisual(ModEntities.JUTSU_VISUAL.get(), level);
        visual.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        visual.entityData.set(DATA_MODEL, model);
        visual.entityData.set(DATA_SCALE, scale);
        visual.entityData.set(DATA_LIFETIME, Math.max(1, lifetimeTicks));
        visual.entityData.set(DATA_HIDDEN_FROM, hiddenFrom == null ? -1 : hiddenFrom.getId());
        CompoundTag tag = new CompoundTag();
        tag.putFloat("spin", animation.spinDegreesPerTick());
        tag.putFloat("amplitude", animation.pulseAmplitude());
        tag.putFloat("rate", animation.pulseRate());
        tag.putFloat("overshoot", animation.overshoot());
        tag.putInt("frames", animation.frames());
        tag.putInt("frameTicks", animation.frameTicks());
        tag.putBoolean("grows", grows);
        tag.putInt("intro", intro);
        tag.putInt("first", firstFrame);
        visual.entityData.set(DATA_ANIMATION, tag);
        return visual;
    }

    /** Lo pone en el mundo, con todo ya decidido. */
    public void show() {
        level().addFreshEntity(this);
    }

    /**
     * Con la luz del sitio (F11/DJT-317), para lo que imita bloques: a plena luz, de noche se ve mas claro que ellos. Lo que
     * brilla (fuego, rayo, chakra) no lo pide.
     */
    public void useWorldLight() {
        entityData.set(DATA_WORLD_LIGHT, true);
    }

    /** Cuantos de sus ultimos fotogramas son de salida (F11/DJT-319). */
    public void endWith(int outroFrames) {
        CompoundTag tag = entityData.get(DATA_ANIMATION).copy();
        tag.putInt("outro", outroFrames);
        entityData.set(DATA_ANIMATION, tag);
    }

    /** Gira hacia quien lo mira, cada cual por su lado: es un dibujo plano y de perfil no se veria (F11/DJT-339). */
    public void faceViewer() {
        CompoundTag tag = entityData.get(DATA_ANIMATION).copy();
        tag.putBoolean("facing", true);
        entityData.set(DATA_ANIMATION, tag);
    }

    /** Plano y siempre de cara a quien lo mira, tambien desde arriba, girando sobre si mismo como una rueda (DJT-379). */
    public void wheel(float degreesPerTick) {
        put(tag -> tag.putFloat("wheel", degreesPerTick));
    }

    public boolean isWheel() {
        return entityData.get(DATA_ANIMATION).contains("wheel");
    }

    public float wheelDegrees(float age) {
        return age * entityData.get(DATA_ANIMATION).getFloat("wheel");
    }

    /** Se encoge si la camara esta dentro: pegado a la cara taparia la vista entera (DJT-379). */
    public void clearNearCamera() {
        put(tag -> tag.putBoolean("clear", true));
    }

    public boolean isClearNearCamera() {
        return entityData.get(DATA_ANIMATION).getBoolean("clear");
    }

    /**
     * Quien llega aparece de golpe donde esta el servidor (DJT-379). Minecraft lleva a los demas de un sitio a otro en tres
     * ticks, y se veia a quien viaja cruzar el aire.
     */
    public void snap(LivingEntity arriving) {
        put(tag -> {
            tag.putInt("snap", arriving.getId());
            tag.putDouble("snapX", arriving.getX());
            tag.putDouble("snapY", arriving.getY());
            tag.putDouble("snapZ", arriving.getZ());
        });
    }

    private void snapArriving() {
        CompoundTag tag = entityData.get(DATA_ANIMATION);
        if (tag.contains("snap") && level().getEntity(tag.getInt("snap")) instanceof LivingEntity arriving
                && !arriving.isControlledByLocalInstance()) {
            arriving.moveTo(tag.getDouble("snapX"), tag.getDouble("snapY"), tag.getDouble("snapZ"));
        }
    }

    /** Sus fotogramas salen una vez y se queda en el ultimo lo que le quede de vida (DJT-407). */
    public void playOnce() {
        put(tag -> tag.putBoolean("once", true));
    }

    public boolean playsOnce() {
        return entityData.get(DATA_ANIMATION).getBoolean("once");
    }

    /** Sus fotogramas salen del ultimo al primero: la misma tecnica, deshaciendose (DJT-379). */
    public void playBackwards() {
        put(tag -> tag.putBoolean("backwards", true));
    }

    /** Fotograma que toca, contando que vaya del reves. */
    public int ordered(int frame) {
        return entityData.get(DATA_ANIMATION).getBoolean("backwards") ? animation().frames() - 1 - frame : frame;
    }

    public boolean facesViewer() {
        return entityData.get(DATA_ANIMATION).getBoolean("facing");
    }

    /** Aparece tantos bloques mas arriba, espera quieto y cae hasta su sitio (F11/DJT-339). */
    public void descendFrom(float height, int waitTicks, int ticks) {
        CompoundTag tag = entityData.get(DATA_ANIMATION).copy();
        tag.putFloat("fromHeight", height);
        tag.putInt("fallWait", waitTicks);
        tag.putInt("fallTicks", ticks);
        entityData.set(DATA_ANIMATION, tag);
    }

    /** Crece como una onda en vez de aparecer de golpe (F11/DJT-342). */
    public void growAs(WaveGrowth wave) {
        CompoundTag tag = entityData.get(DATA_ANIMATION).copy();
        tag.putFloat("waveFrom", wave.from());
        tag.putInt("waveTicks", wave.ticks());
        entityData.set(DATA_ANIMATION, tag);
    }

    /** Ensena ese fotograma y se queda en el, hasta que se le diga otro (DJT-507). */
    public void showFrame(int frame) {
        put(tag -> tag.putInt("still", frame));
    }

    public boolean holdsFrame() {
        return entityData.get(DATA_ANIMATION).contains("still");
    }

    public int heldFrame() {
        return entityData.get(DATA_ANIMATION).getInt("still");
    }

    /** Nace pequeno a esa distancia de su sitio, espera quieto y va hasta el creciendo (DJT-507). */
    public void travelFrom(Vec3 offset, float firstSize, int waitTicks, int ticks) {
        put(tag -> {
            tag.putDouble("tripX", offset.x);
            tag.putDouble("tripY", offset.y);
            tag.putDouble("tripZ", offset.z);
            tag.putFloat("tripSize", firstSize);
            tag.putInt("tripWait", waitTicks);
            tag.putInt("tripTicks", ticks);
        });
    }

    public boolean travels() {
        return entityData.get(DATA_ANIMATION).contains("tripTicks");
    }

    /** Que parte del viaje lleva hecha, de 0 a 1. */
    private float trip(float age) {
        CompoundTag tag = entityData.get(DATA_ANIMATION);
        float part = Math.clamp((age - tag.getInt("tripWait")) / Math.max(1, tag.getInt("tripTicks")), 0.0F, 1.0F);
        return part * part * (3.0F - 2.0F * part);
    }

    /** Lo que le falta para llegar a su sitio. */
    public Vec3 tripLeft(float age) {
        CompoundTag tag = entityData.get(DATA_ANIMATION);
        return new Vec3(tag.getDouble("tripX"), tag.getDouble("tripY"), tag.getDouble("tripZ")).scale(1.0D - trip(age));
    }

    public float tripSize(float age) {
        float first = entityData.get(DATA_ANIMATION).getFloat("tripSize") * Math.min(1.0F, age / 4.0F);
        return first + (1.0F - first) * trip(age);
    }

    /** Un punado de rocas sueltas en vez de un modelo solo (DJT-507). */
    public void rocks(RockSwarm swarm) {
        put(swarm::write);
    }

    public boolean isRocks() {
        return entityData.get(DATA_ANIMATION).contains("rocks");
    }

    public RockSwarm rockSwarm() {
        return RockSwarm.read(entityData.get(DATA_ANIMATION));
    }

    /** Agrieta en el dibujo el suelo que tiene debajo, hasta ese radio (DJT-507). */
    public void crackGround(float radius) {
        put(tag -> tag.putFloat("cracks", radius));
    }

    public float crackRadius() {
        return entityData.get(DATA_ANIMATION).getFloat("cracks");
    }

    /** Que parte de su tamano tiene por la onda; 1 si no lo es. */
    public float waveSize(float age) {
        CompoundTag tag = entityData.get(DATA_ANIMATION);
        int ticks = tag.getInt("waveTicks");
        return ticks == 0 ? 1.0F : new WaveGrowth(tag.getFloat("waveFrom"), ticks).sizeAt(age);
    }

    /** Cuanto le falta para llegar abajo, en bloques. */
    public float heightLeft(float age) {
        CompoundTag tag = entityData.get(DATA_ANIMATION);
        float sunk = tag.contains("sinkTicks")
                ? Math.clamp(1.0F - (lifetime() - age) / tag.getInt("sinkTicks"), 0.0F, 1.0F) * tag.getFloat("sinkDepth") : 0.0F;
        return Descent.heightLeft(age, tag.getFloat("fromHeight"), tag.getInt("fallWait"), tag.getInt("fallTicks")) - sunk;
    }

    /** Al final baja esa altura, para meterse en el suelo (DJT-515). */
    public void sinkAtEnd(float depth, int ticks) {
        put(tag -> {
            tag.putFloat("sinkDepth", depth);
            tag.putInt("sinkTicks", ticks);
        });
    }

    /** Pegado a una criatura (F11/DJT-370): el cliente lo dibuja sobre ella, con su giro y estirado a su tamano. */
    public void follow(LivingEntity host) {
        put(tag -> tag.putInt("host", host.getId()));
    }

    /** A quien va pegado, si el cliente la conoce; {@code null} si no va con nadie o no esta. */
    public LivingEntity host() {
        return follows() && level().getEntity(entityData.get(DATA_ANIMATION).getInt("host")) instanceof LivingEntity host ? host : null;
    }

    public boolean follows() {
        return entityData.get(DATA_ANIMATION).contains("host");
    }

    /** Tumbado y girando por encima de la cabeza de quien sigue, que no lo ve en primera persona (DJT-395). */
    public void hoverAbove(LivingEntity host) {
        follow(host);
        put(tag -> tag.putBoolean("above", true));
    }

    public boolean hoversAbove() {
        return entityData.get(DATA_ANIMATION).getBoolean("above");
    }

    /** Estirado: ancho, alto y largo (F11/DJT-370). */
    public void stretch(FlameFit fit) {
        put(tag -> {
            tag.putFloat("side", fit.side());
            tag.putFloat("up", fit.up());
            tag.putFloat("front", fit.front());
        });
    }

    /** Como va estirado: a la medida de quien lo lleva, o la que se le dio. */
    public FlameFit fit(LivingEntity host) {
        if (host != null) {
            return FlameFit.of(host.getBbWidth(), host.getBbHeight());
        }
        CompoundTag tag = entityData.get(DATA_ANIMATION);
        return tag.contains("up") ? new FlameFit(tag.getFloat("side"), tag.getFloat("up"), tag.getFloat("front"))
                : new FlameFit(1.0F, 1.0F, 1.0F);
    }

    /** Brota de abajo arriba en esos ticks (F11/DJT-370). */
    public void sprout(int ticks) {
        put(tag -> tag.putInt("sprout", ticks));
    }

    /** Mengua hacia el suelo en esos ticks y desaparece (F11/DJT-370). */
    public void wither(int ticks) {
        if (!entityData.get(DATA_ANIMATION).contains("wither")) {
            put(tag -> tag.putInt("wither", ticks));
            entityData.set(DATA_LIFETIME, tickCount + ticks);
        }
    }

    /** Se va en una nube de esas particulas (DJT-427). Si el mundo se cierra antes, no queda nada. */
    public void endInSmoke(int particles) {
        endSmoke = particles;
    }

    /** Le quedan esos ticks, los que tuviera (DJT-409). */
    public void endIn(int ticks) {
        entityData.set(DATA_LIFETIME, tickCount + ticks);
    }

    /** Mengua sola en sus ultimos ticks (F11/DJT-372). */
    public void witherAtEnd(int ticks) {
        put(tag -> tag.putInt("last", ticks));
    }

    /** Si se dibuja apoyado en el suelo y estirado. */
    public boolean stands() {
        return entityData.get(DATA_ANIMATION).contains("up");
    }

    /** Que parte de su altura tiene, entre brotar y menguar; 1 si no hace nada de eso. */
    public float standing(float partialTick) {
        CompoundTag tag = entityData.get(DATA_ANIMATION);
        float age = tickCount + partialTick;
        float size = 1.0F;
        if (tag.getInt("sprout") > 0) {
            float left = 1.0F - Math.min(1.0F, age / tag.getInt("sprout"));
            size = 1.0F - left * left;
        }
        if (tag.getInt("last") > 0) {
            size *= Math.clamp((lifetime() - age) / tag.getInt("last"), 0.0F, 1.0F);
        }
        if (tag.getInt("wither") > 0) {
            size *= Math.clamp(1.0F - (age - Math.max(0, witherStart)) / tag.getInt("wither"), 0.0F, 1.0F);
        }
        return size;
    }

    /**
     * Es una burbuja (DJT-501): el cliente redondea el modelo, lo tine y lo deja casi transparente en el centro y mas marcado en
     * el borde, se mire desde donde se mire.
     */
    public void shell(ShellLook look) {
        put(look::write);
    }

    public boolean isShell() {
        return entityData.get(DATA_ANIMATION).contains("shell");
    }

    public ShellLook shellLook() {
        return ShellLook.read(entityData.get(DATA_ANIMATION));
    }

    /**
     * Preta se lo traga (DJT-504): el modelo encoge y va hacia esa criatura por un cuello de luz.
     *
     * @param tint      color del borde del cuello
     * @param showModel si no, solo se ve el cuello
     */
    public void swallowedBy(LivingEntity eater, int tint, boolean showModel) {
        put(tag -> {
            tag.putInt("eater", eater.getId());
            tag.putInt("tint", tint);
            tag.putBoolean("bare", !showModel);
        });
    }

    public boolean isSwallowed() {
        return entityData.get(DATA_ANIMATION).contains("eater");
    }

    /** Quien se lo traga, o {@code null} si ya no esta. */
    public LivingEntity eater() {
        return level().getEntity(entityData.get(DATA_ANIMATION).getInt("eater")) instanceof LivingEntity eater ? eater : null;
    }

    public int neckTint() {
        return entityData.get(DATA_ANIMATION).getInt("tint");
    }

    public boolean isOnlyNeck() {
        return entityData.get(DATA_ANIMATION).getBoolean("bare");
    }

    /** Es el Susanoo de quien sigue (DJT-524): el cliente lo forma, lo tine y lo consume. */
    public void susanoo(SusanooLook look) {
        put(look::write);
    }

    public boolean isSusanoo() {
        return entityData.get(DATA_ANIMATION).contains("susanoo");
    }

    public SusanooLook susanooLook() {
        CompoundTag tag = entityData.get(DATA_ANIMATION);
        if (tag != susanooTag) { // cada cambio trae otra etiqueta: asi no se lee en cada cuadro
            susanooTag = tag;
            susanooLook = SusanooLook.read(tag);
        }
        return susanooLook;
    }

    /** Se apaga: se consume y desaparece solo. */
    public void endSusanoo() {
        susanoo(susanooLook().endingAt(level().getGameTime()));
        entityData.set(DATA_LIFETIME, tickCount + SusanooReveal.TICKS + 2);
    }

    /** Mientras se ve, quien lanza adopta esa postura durante esos ticks (DJT-501). */
    public void pose(LivingEntity caster, CasterPose pose, int ticks) {
        put(tag -> {
            tag.putInt("poser", caster.getId());
            tag.putInt("pose", pose.ordinal());
            tag.putInt("poseTicks", ticks);
        });
    }

    private void applyPose() {
        CompoundTag tag = entityData.get(DATA_ANIMATION);
        if (tag.contains("poser")) {
            CasterPose.start(tag.getInt("poser"), CasterPose.byId(tag.getInt("pose")), level().getGameTime(), tag.getInt("poseTicks"));
        }
    }

    private void put(Consumer<CompoundTag> change) {
        CompoundTag tag = entityData.get(DATA_ANIMATION).copy();
        change.accept(tag);
        entityData.set(DATA_ANIMATION, tag);
    }

    public int outroFrames() {
        return entityData.get(DATA_ANIMATION).getInt("outro");
    }

    public boolean usesWorldLight() {
        return entityData.get(DATA_WORLD_LIGHT);
    }

    /**
     * Cliente: la luz con la que dibujarlo. Cuando aparecen los bloques queda enterrado en ellos, donde no hay luz, asi que
     * se queda con la ultima de cuando estaba al aire.
     */
    public int visibleLight(int packedLight) {
        if (openLight < 0 || !level().getBlockState(blockPosition()).isSolidRender(level(), blockPosition())) {
            openLight = packedLight;
        }
        return openLight;
    }

    public ItemStack model() {
        return entityData.get(DATA_MODEL);
    }

    public float scale() {
        return entityData.get(DATA_SCALE);
    }

    public int lifetime() {
        return entityData.get(DATA_LIFETIME);
    }

    public boolean grows() {
        return entityData.get(DATA_ANIMATION).getBoolean("grows");
    }

    public int introFrames() {
        return entityData.get(DATA_ANIMATION).getInt("intro");
    }

    public int firstFrame() {
        return entityData.get(DATA_ANIMATION).getInt("first");
    }

    /** Su caja es minuscula y con la cuenta de vanilla una cupula de doce bloques dejaria de verse a treinta. */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double far = isSusanoo() ? SUSANOO_BLOCKS : VISIBLE_BLOCKS;
        return distance < far * far;
    }

    public boolean isHiddenFrom(Entity viewer) {
        return viewer != null && viewer.getId() == entityData.get(DATA_HIDDEN_FROM);
    }

    public ProjectileAnimationSpec animation() {
        if (animation == null) {
            CompoundTag tag = entityData.get(DATA_ANIMATION);
            animation = tag.isEmpty() ? ProjectileAnimationSpec.DEFAULT
                    : new ProjectileAnimationSpec(tag.getFloat("spin"), tag.getFloat("amplitude"), tag.getFloat("rate"),
                            tag.getFloat("overshoot"), tag.getInt("frames"), tag.getInt("frameTicks"));
        }
        return animation;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && tickCount == 1) {
            snapArriving();
            applyPose();
        }
        if (level() instanceof ServerLevel server && tickCount >= lifetime()) {
            if (endSmoke > 0) {
                server.sendParticles(ParticleTypes.POOF, getX(), getY() - 0.5D, getZ(), endSmoke, 0.5D, 0.35D, 0.5D, 0.02D);
            }
            discard();
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_MODEL, ItemStack.EMPTY);
        builder.define(DATA_SCALE, 1.0F);
        builder.define(DATA_LIFETIME, 1);
        builder.define(DATA_HIDDEN_FROM, -1);
        builder.define(DATA_WORLD_LIGHT, false);
        builder.define(DATA_ANIMATION, new CompoundTag());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_ANIMATION.equals(key)) {
            animation = null;
            if (witherStart < 0 && entityData.get(DATA_ANIMATION).contains("wither")) {
                witherStart = tickCount;
            }
        }
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
