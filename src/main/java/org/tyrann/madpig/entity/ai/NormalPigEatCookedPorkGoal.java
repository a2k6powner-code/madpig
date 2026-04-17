package org.tyrann.madpig.entity.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.pathfinder.Path;
import org.tyrann.madpig.event.ModEventBusEvents;

import java.util.EnumSet;
import java.util.List;

public class NormalPigEatCookedPorkGoal extends Goal {
    private final Pig pig;
    private ItemEntity targetItem;
    private int eatTimer;
    private Path path;
    private int pathUpdateTimer;

    public NormalPigEatCookedPorkGoal(Pig pig) {
        this.pig = pig;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        List<ItemEntity> nearbyItems = pig.level().getEntitiesOfClass(ItemEntity.class,
            pig.getBoundingBox().inflate(10.0D));
        
        for (ItemEntity item : nearbyItems) {
            if (item.isAlive() && item.getItem().is(Items.COOKED_PORKCHOP)) {
                this.targetItem = item;
                return true;
            }
        }
        return false;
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
        pig.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (this.targetItem != null && this.targetItem.isAlive()) {
            double distance = pig.distanceTo(this.targetItem);
            
            if (distance > 1.5D) {
                this.moveToItem();
            } else {
                this.eatTimer++;
                if (this.eatTimer >= 60) {
                    this.eatItem();
                    this.eatTimer = 0;
                }
            }
            
            pig.getLookControl().setLookAt(this.targetItem);
        }
    }

    private void moveToItem() {
        this.pathUpdateTimer--;
        
        if (this.pathUpdateTimer <= 0) {
            this.pathUpdateTimer = 10;
            this.path = pig.getNavigation().createPath(this.targetItem, 0);
            
            if (this.path != null) {
                pig.getNavigation().moveTo(this.path, 1.0D);
            }
        }
        
        if (this.path == null || this.path.isDone()) {
            pig.getNavigation().moveTo(this.targetItem, 1.0D);
        }
    }

    private void eatItem() {
        if (this.targetItem != null && this.targetItem.isAlive()) {
            spawnEatParticles();
            playEatSound();
            swingArm();
            
            ModEventBusEvents.tryInfectAfterEating(pig, pig.level());
            
            this.targetItem.discard();
        }
    }

    private void spawnEatParticles() {
        if (!pig.level().isClientSide) {
            ServerLevel serverLevel = (ServerLevel) pig.level();
            BlockPos pos = pig.blockPosition();
            
            for (int i = 0; i < 8; i++) {
                serverLevel.sendParticles(
                    net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,
                    pos.getX() + 0.5,
                    pos.getY() + 0.5,
                    pos.getZ() + 0.5,
                    1,
                    pig.getRandom().nextGaussian() * 0.15,
                    pig.getRandom().nextGaussian() * 0.15,
                    pig.getRandom().nextGaussian() * 0.15,
                    0.05
                );
            }
        }
    }

    private void playEatSound() {
        pig.playSound(SoundEvents.GENERIC_EAT, 0.8F, 1.2F);
    }

    private void swingArm() {
        pig.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
    }

    @Override
    public boolean canContinueToUse() {
        return this.targetItem != null && this.targetItem.isAlive() && this.targetItem.getItem().is(Items.COOKED_PORKCHOP);
    }
}
