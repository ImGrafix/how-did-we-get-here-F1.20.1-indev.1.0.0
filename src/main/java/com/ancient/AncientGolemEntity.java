package com.ancient;
import net.minecraft.entity.EntityStatuses;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import org.joml.Vector3f;
import java.util.EnumSet;

public class AncientGolemEntity extends IronGolemEntity {
    private final ServerBossBar bar = new ServerBossBar(Text.literal("The Ancient Golem"),
            BossBar.Color.GREEN, BossBar.Style.NOTCHED_10);

    public AncientGolemEntity(EntityType<? extends IronGolemEntity> type, World world) { super(type, world); }

    public static DefaultAttributeContainer.Builder attributes() {
        return IronGolemEntity.createIronGolemAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 300)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.27)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 40);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(1, new TelegraphGoal());
        goalSelector.add(7, new LookAtEntityGoal(this, PlayerEntity.class, 16f));
        targetSelector.add(1, new RevengeGoal(this));
        targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) { return ActionResult.PASS; }

    @Override
    protected void mobTick() {
        super.mobTick();
        bar.setPercent(getHealth() / getMaxHealth());
    }
    @Override
    public void onStartedTrackingBy(ServerPlayerEntity p) { super.onStartedTrackingBy(p); bar.addPlayer(p); }
    @Override
    public void onStoppedTrackingBy(ServerPlayerEntity p) { super.onStoppedTrackingBy(p); bar.removePlayer(p); }

    /** Chase, DING + flash, short wind-up, then hit. */
    private class TelegraphGoal extends Goal {
        private int windup, cooldown;
        private boolean slam;

        TelegraphGoal() { setControls(EnumSet.of(Control.MOVE, Control.LOOK)); }
        @Override public boolean canStart() { return getTarget() != null && getTarget().isAlive(); }
        @Override public boolean shouldContinue() { return canStart(); }
        @Override public boolean shouldRunEveryTick() { return true; }
        @Override public void stop() { windup = 0; getNavigation().stop(); }

        @Override
        public void tick() {
            var target = getTarget();
            if (target == null) return;
            ServerWorld world = (ServerWorld) getWorld();
            getLookControl().lookAt(target, 30f, 30f);
            if (windup > 0) {
                getNavigation().stop();
                if (--windup == 0) strike(world);
                return;
            }
            if (cooldown > 0) cooldown--;
            double distance = distanceTo(target);
            if (distance > 3) getNavigation().startMovingTo(target, 1.0);
            if (cooldown == 0 && distance < 5) {
                slam = random.nextInt(3) == 0;
                windup = slam ? 24 : 14;
                Vector3f color = slam ? new Vector3f(1f, 0f, 0f) : new Vector3f(1f, 0.9f, 0f);
                world.spawnParticles(new DustParticleEffect(color, 2.5f), getX(), getEyeY() + 0.3, getZ(), 60, 0.5, 0.3, 0.5, 0);
                world.spawnParticles(ParticleTypes.FLASH, getX(), getEyeY() + 0.3, getZ(), 1, 0, 0, 0, 0);
                playSound(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 2.5f, slam ? 1.2f : 2.0f);
            }
        }

        private void strike(ServerWorld world) {
            world.sendEntityStatus(AncientGolemEntity.this, EntityStatuses.PLAY_ATTACK_SOUND);
            double range = slam ? 7 : 4;
            for (PlayerEntity p : world.getPlayers()) {
                if (distanceTo(p) > range || (slam && !p.isOnGround())) continue;
                if (p.damage(getDamageSources().mobAttack(AncientGolemEntity.this), slam ? 10f : 7f)) {
                    p.addVelocity(0, slam ? 0.7 : 0.35, 0);
                    p.velocityModified = true;
                }
            }
            if (slam) {
                world.spawnParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.2, getZ(), 20, 3, 0.1, 3, 0);
                playSound(SoundEvents.ENTITY_GENERIC_EXPLODE, 1.5f, 0.7f);
            }
            cooldown = 30;
        }
    }
}
