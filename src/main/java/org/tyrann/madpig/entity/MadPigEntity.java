package org.tyrann.madpig.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import org.jetbrains.annotations.NotNull;
import org.tyrann.madpig.event.ModEventBusEvents;

import java.util.EnumSet;
import java.util.List;

public class MadPigEntity extends Pig {
    
    private static final EntityDataAccessor<Boolean> DATA_STARE_TARGET = 
        SynchedEntityData.defineId(MadPigEntity.class, EntityDataSerializers.BOOLEAN);
    
    public MadPigEntity(EntityType<? extends Pig> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_STARE_TARGET, false);
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putBoolean("IsStaring", this.isStaringAtPlayer());
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        this.setCustomStareTarget(compound.getBoolean("IsStaring"));
    }

    public void setCustomStareTarget(boolean staring) {
        this.entityData.set(DATA_STARE_TARGET, staring);
    }

    public boolean isStaringAtPlayer() {
        return this.entityData.get(DATA_STARE_TARGET);
    }

    @Override
    public void tick() {
        super.tick();
        
        if (this.isStaringAtPlayer() && !this.level().isClientSide) {
            Player nearestPlayer = this.level().getNearestPlayer(this, 32.0D);
            if (nearestPlayer != null && this.hasLineOfSight(nearestPlayer)) {
                this.getLookControl().setLookAt(nearestPlayer);
            }
        }
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.25));
        this.goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        this.goalSelector.addGoal(3, new TemptGoal(this, 1.2, Ingredient.of(Items.CARROT_ON_A_STICK), false));
        this.goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
        this.goalSelector.addGoal(5, new MadPigEatMeatGoal(this, 1.0D, true));
        this.goalSelector.addGoal(6, new MadPigEatDroppedPorkGoal(this));
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1.0));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    public static AttributeSupplier.@NotNull Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 10.0D)
            .add(Attributes.MOVEMENT_SPEED, 0.35D)
            .add(Attributes.FOLLOW_RANGE, 24.0D)
            .add(Attributes.ATTACK_DAMAGE, 3.0D);
    }

    @Override
    public boolean canBeLeashed(@NotNull Player player) {
        return true;
    }

    static class MadPigEatMeatGoal extends Goal {
        private final MadPigEntity madPig;
        private final double speedModifier;
        private final boolean followingTargetEvenIfNotSeen;
        private LivingEntity targetPig;
        private int attackInterval;
        private int nextAttackTick;
        private Path path;
        private int pathUpdateTimer;

        public MadPigEatMeatGoal(MadPigEntity madPig, double speedModifier, boolean followingTargetEvenIfNotSeen) {
            this.madPig = madPig;
            this.speedModifier = speedModifier;
            this.followingTargetEvenIfNotSeen = followingTargetEvenIfNotSeen;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            List<Pig> nearbyPigs = madPig.level().getEntitiesOfClass(Pig.class, 
                madPig.getBoundingBox().inflate(12.0D));
            
            for (Pig pig : nearbyPigs) {
                if (pig != madPig && pig.isAlive() && !(pig instanceof MadPigEntity)) {
                    this.targetPig = pig;
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            if (this.targetPig == null || !this.targetPig.isAlive()) {
                return false;
            }
            
            if (!this.followingTargetEvenIfNotSeen) {
                return madPig.getSensing().hasLineOfSight(this.targetPig);
            }
            
            return true;
        }

        @Override
        public void start() {
            this.pathUpdateTimer = 0;
            this.nextAttackTick = 0;
        }

        @Override
        public void stop() {
            this.targetPig = null;
            this.path = null;
            madPig.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (this.targetPig != null) {
                madPig.getLookControl().setLookAt(this.targetPig, 30.0F, 30.0F);
                
                double distanceSq = madPig.distanceToSqr(this.targetPig);
                
                if (distanceSq <= 2.5D && this.nextAttackTick <= 0) {
                    this.performAttack();
                    this.nextAttackTick = 40;
                } else if (distanceSq > 2.5D) {
                    this.moveToTarget();
                }
                
                if (this.nextAttackTick > 0) {
                    this.nextAttackTick--;
                }
            }
        }

        private void moveToTarget() {
            this.pathUpdateTimer--;
            
            if (this.pathUpdateTimer <= 0) {
                this.pathUpdateTimer = 10;
                this.path = madPig.getNavigation().createPath(this.targetPig, 0);
                
                if (this.path != null) {
                    madPig.getNavigation().moveTo(this.path, this.speedModifier);
                }
            }
            
            if (this.path == null || this.path.isDone()) {
                madPig.getNavigation().moveTo(this.targetPig, this.speedModifier);
            }
        }

        private void performAttack() {
            if (this.targetPig != null && this.targetPig.isAlive()) {
                double distance = madPig.distanceTo(this.targetPig);
                
                if (distance < 2.0D) {
                    this.targetPig.hurt(madPig.damageSources().mobAttack(madPig), 3.0F);
                    
                    ModEventBusEvents.triggerInfectionOnWitness(madPig, this.targetPig, madPig.level());
                    
                    if (!this.targetPig.isAlive()) {
                        spawnEatParticles();
                        playEatSound();
                    }
                    
                    madPig.swing(InteractionHand.MAIN_HAND);
                }
            }
        }

        private void spawnEatParticles() {
            if (!madPig.level().isClientSide) {
                ServerLevel serverLevel = (ServerLevel) madPig.level();
                BlockPos pos = madPig.blockPosition();
                
                for (int i = 0; i < 10; i++) {
                    serverLevel.sendParticles(
                        net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,
                        pos.getX() + 0.5,
                        pos.getY() + 0.5,
                        pos.getZ() + 0.5,
                        1,
                        madPig.getRandom().nextGaussian() * 0.2,
                        madPig.getRandom().nextGaussian() * 0.2,
                        madPig.getRandom().nextGaussian() * 0.2,
                        0.1
                    );
                }
            }
        }

        private void playEatSound() {
            madPig.playSound(SoundEvents.GENERIC_EAT, 1.0F, 1.0F);
        }
    }

    static class MadPigEatDroppedPorkGoal extends Goal {
        private final MadPigEntity madPig;
        private ItemEntity targetItem;
        private int eatTimer;
        private Path path;
        private int pathUpdateTimer;

        public MadPigEatDroppedPorkGoal(MadPigEntity madPig) {
            this.madPig = madPig;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            List<ItemEntity> nearbyItems = madPig.level().getEntitiesOfClass(ItemEntity.class,
                madPig.getBoundingBox().inflate(10.0D));
            
            for (ItemEntity item : nearbyItems) {
                if (item.isAlive() && isPorkProduct(item.getItem())) {
                    this.targetItem = item;
                    return true;
                }
            }
            return false;
        }

        private boolean isPorkProduct(ItemStack stack) {
            return stack.is(Items.PORKCHOP) || stack.is(Items.COOKED_PORKCHOP);
        }

        @Override
        public void start() {
            this.eatTimer = 0;
            this.pathUpdateTimer = 0;
            this.path = null;
        }

        @Override
        public void stop() {
            this.targetItem = null;
            this.path = null;
            madPig.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (this.targetItem != null && this.targetItem.isAlive()) {
                double distance = madPig.distanceTo(this.targetItem);
                
                if (distance > 1.5D) {
                    this.moveToItem();
                } else {
                    this.eatTimer++;
                    if (this.eatTimer >= 60) {
                        this.eatItem();
                        this.eatTimer = 0;
                    }
                }
                
                madPig.getLookControl().setLookAt(this.targetItem);
            }
        }

        private void moveToItem() {
            this.pathUpdateTimer--;
            
            if (this.pathUpdateTimer <= 0) {
                this.pathUpdateTimer = 10;
                this.path = madPig.getNavigation().createPath(this.targetItem, 0);
                
                if (this.path != null) {
                    madPig.getNavigation().moveTo(this.path, 0.8D);
                }
            }
            
            if (this.path == null || this.path.isDone()) {
                madPig.getNavigation().moveTo(this.targetItem, 0.8D);
            }
        }

        private void eatItem() {
            if (this.targetItem != null && this.targetItem.isAlive()) {
                spawnEatParticles();
                playEatSound();
                this.targetItem.discard();
            }
        }

        private void spawnEatParticles() {
            if (!madPig.level().isClientSide) {
                ServerLevel serverLevel = (ServerLevel) madPig.level();
                BlockPos pos = madPig.blockPosition();
                
                for (int i = 0; i < 8; i++) {
                    serverLevel.sendParticles(
                        net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,
                        pos.getX() + 0.5,
                        pos.getY() + 0.5,
                        pos.getZ() + 0.5,
                        1,
                        madPig.getRandom().nextGaussian() * 0.15,
                        madPig.getRandom().nextGaussian() * 0.15,
                        madPig.getRandom().nextGaussian() * 0.15,
                        0.05
                    );
                }
            }
        }

        private void playEatSound() {
            madPig.playSound(SoundEvents.GENERIC_EAT, 0.8F, 1.2F);
        }

        @Override
        public boolean canContinueToUse() {
            return this.targetItem != null && this.targetItem.isAlive() && isPorkProduct(this.targetItem.getItem());
        }
    }
}
