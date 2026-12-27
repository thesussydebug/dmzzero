package com.dmzzero.blast;

import com.dmzzero.ZeroConfig;
import com.dmzzero.chamber.Training;
import com.dmzzero.duel.Duels;
import com.dmzzero.realm.Battles;
import com.dragonminez.common.combat.logic.player.TargetHelper;
import com.dragonminez.common.init.MainSounds;
import com.dragonminez.common.init.entities.ki.AbstractKiProjectile;
import com.dragonminez.common.init.entities.ki.KiBlastEntity;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;

public final class ChainBall extends KiBlastEntity {
    private static final double BURST_WIDTH = 5;
    private static final double SWEEP_MARGIN = 0.3;
    private static final int SPARE_LIFE = 10;
    private static final int PULSE = 10;
    private static final float LOUDNESS = 0.7f;
    private static final float HIGHER_EACH_JUMP = 0.15f;

    private final ServerPlayer shooter;
    private final IntSet reached = new IntOpenHashSet();
    private final int jumps = ZeroConfig.SERVER.kiBlastChainJumps.get();
    private final float blastDamage;
    private final float blastSize;
    private final float blastSpeed;
    private Vec3 before;
    private LivingEntity next;
    private int ticksLeft;
    private float pace;
    private float shrink;
    private int jumped;
    private boolean struck;
    private boolean pulsing;

    ChainBall(ServerPlayer shooter, AbstractKiProjectile model) {
        super(shooter.level(), shooter);
        this.shooter = shooter;
        blastDamage = model.getKiDamage();
        blastSize = model.getSize();
        blastSpeed = model.getKiSpeed();
        KiBlastShots.launch(this, shooter, model);
        endAt(getMaxLife());
        before = position();
        weaken();
    }

    @Override
    public void tick() {
        before = position();
        super.tick();
        if (next != null && !isRemoved() && inside(next)) onHit(new EntityHitResult(next));
        struck = false;
        if (next != null && !isRemoved()) follow();
    }

    @Override
    protected void onKiTick() {
        pulsing = tickCount < getMaxLife();
        super.onKiTick();
        pulsing = false;
    }

    @Override
    public boolean shouldDamage(Entity entity) {
        return !pulsing && !(mine() && reached.contains(TargetHelper.resolveHittable(entity).getId())) && super.shouldDamage(entity);
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && (jumped == 0 || !mine() || foe(TargetHelper.resolveHittable(entity)));
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        touch(hit.getEntity());
        super.onHitEntity(hit);
    }

    @Override
    public boolean applyDamageOrHeal(Entity hit, float amount) {
        boolean landed = super.applyDamageOrHeal(hit, amount);
        reached.add(TargetHelper.resolveHittable(hit).getId());
        struck = true;
        return landed;
    }

    @Override
    protected float scaledDestructionRadius(float radius) {
        return super.scaledDestructionRadius(radius * shrink);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason != RemovalReason.DISCARDED || !struck || !jump()) super.remove(reason);
    }

    private void touch(Entity body) {
        Vec3 from = position();
        body.getBoundingBox().inflate(getBbWidth() / 2).clip(from, from.add(getDeltaMovement())).ifPresent(this::setPos);
    }

    private boolean jump() {
        struck = false;
        if (jumped >= jumps || !mine()) return false;
        if (!level().noCollision(this)) setPos(before);
        aim(nearestFoe(BURST_WIDTH));
        if (next == null) return false;
        endAt(tickCount + ticksLeft + SPARE_LIFE);
        jumped++;
        weaken();
        level().playSound(null, getX(), getY(), getZ(), MainSounds.KIBLAST_ATTACK.get(), SoundSource.PLAYERS, LOUDNESS, 1 + HIGHER_EACH_JUMP * jumped);
        return true;
    }

    private void endAt(int tick) {
        setMaxLife(tick % PULSE == 0 ? tick + 1 : tick);
    }

    private void weaken() {
        float share = ChainMath.share(ZeroConfig.SERVER.kiBlastChainDamage.get(), jumped, jumps);
        shrink = ChainMath.shrink(share);
        setKiDamage(blastDamage * share);
        setSize(blastSize * shrink);
    }

    private void aim(LivingEntity foe) {
        next = foe;
        if (foe == null) return;
        ticksLeft = TargetMath.ticks(ZeroConfig.SERVER.kiBlastChainFlight.get());
        pace = (float) TargetMath.speed(center(this).distanceTo(center(foe)), ticksLeft);
    }

    private void follow() {
        if (!mine()) next = null;
        else if (!foe(next)) aim(nearestFoe(0));
        if (next == null) return;
        Vec3 way = center(next).subtract(center(this));
        shoot(way.x, way.y, way.z, ChainMath.pace(way.length(), ticksLeft--, pace, blastSpeed), 0f);
        hasImpulse = true;
    }

    private LivingEntity nearestFoe(double burstWidth) {
        Vec3 from = center(this);
        double reach = ZeroConfig.SERVER.kiBlastChainReach.get();
        AABB burst = AABB.ofSize(from, burstWidth, burstWidth, burstWidth);
        return level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(from, 2 * reach, 2 * reach, 2 * reach),
                        e -> foe(e) && !burst.intersects(e.getBoundingBox()) && center(e).closerThan(from, reach) && clear(from, center(e)))
                .stream().min(Comparator.comparingDouble(e -> center(e).distanceToSqr(from))).orElse(null);
    }

    private boolean inside(LivingEntity body) {
        return mine() && foe(body) && body.getBoundingBox().inflate(SWEEP_MARGIN).contains(position());
    }

    private boolean mine() {
        return getOwner() == shooter;
    }

    private boolean foe(Entity e) {
        if (!(e instanceof LivingEntity) || e == shooter || !e.isAlive() || e.level() != level() || !shouldDamage(e)) return false;
        if (e instanceof Player) return e instanceof ServerPlayer rival && (Duels.opponents(shooter, rival) || Battles.foes(shooter, rival));
        boolean hunting = e instanceof Mob mob && mob.getTarget() == shooter;
        return hunting || e instanceof Enemy && !(e instanceof NeutralMob) && !Training.isCopy(e);
    }

    @SuppressWarnings("deprecation")
    private boolean clear(Vec3 from, Vec3 to) {
        if (!level().hasChunksAt(BlockPos.containing(from), BlockPos.containing(to))) return false;
        return level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    private static Vec3 center(Entity e) {
        return e.getBoundingBox().getCenter();
    }
}
