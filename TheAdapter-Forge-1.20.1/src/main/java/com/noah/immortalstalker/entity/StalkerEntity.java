package com.noah.immortalstalker.entity;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class StalkerEntity extends Monster {
    private int adaptation = 0;
    private int soundTimer = 0;
    private int leapCooldown = 0;

    public StalkerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 1000.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.30D)
                .add(Attributes.FOLLOW_RANGE, 256.0D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    public void setAdaptation(int level) {
        this.adaptation = Math.max(0, level);
        double speed = 0.30D + Math.min(adaptation, 12) * 0.025D;
        if (getAttribute(Attributes.MOVEMENT_SPEED) != null) {
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(speed);
        }
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0D, true));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;

        LivingEntity target = getTarget();
        if (target instanceof Player player && player.isAlive()) {
            getNavigation().moveTo(player, 1.0D + adaptation * 0.05D);

            if (adaptation >= 2 && player.isFallFlying() && leapCooldown <= 0) {
                Vec3 direction = player.position().subtract(position()).normalize();
                setDeltaMovement(direction.x * (0.75D + adaptation * 0.05D),
                        0.75D + adaptation * 0.04D,
                        direction.z * (0.75D + adaptation * 0.05D));
                hasImpulse = true;
                leapCooldown = Math.max(18, 55 - adaptation * 3);
            }
            if (distanceTo(player) < 2.2D && tickCount % 20 == 0) {
                player.hurt(damageSources().mobAttack(this), 5.0F + Math.min(adaptation, 10));
            }
        }

        if (leapCooldown > 0) leapCooldown--;

        if (++soundTimer >= 35) {
            soundTimer = 0;
            Player nearest = level().getNearestPlayer(this, 128.0D);
            if (nearest != null) {
                double distance = distanceTo(nearest);
                float volume = (float)(1.2D + Math.max(0.0D, 1.0D - distance / 110.0D) * 3.2D);
                float pitch = 0.75F + (level().random.nextFloat() * 0.18F);
                level().playSound(null, blockPosition(), SoundEvents.ENDERMAN_AMBIENT,
                        SoundSource.HOSTILE, volume, pitch);
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENDERMAN_AMBIENT;
    }

    @Override
    public MobType getMobType() {
        return MobType.UNDEFINED;
    }

    @Override
    public Component getName() {
        return Component.literal("The Adapter");
    }
}
