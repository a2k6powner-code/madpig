package org.tyrann.madpig.event;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.tyrann.madpig.entity.MadPigEntity;
import org.tyrann.madpig.entity.ai.NormalPigEatCookedPorkGoal;

import java.util.List;

public class ModEventBusEvents {

    public static void onEntityJoinWorld(EntityJoinLevelEvent event) {
        Entity entity = event.getEntity();
        Level level = event.getLevel();
        
        if (entity instanceof Pig pig && !(entity instanceof MadPigEntity)) {
            if (!level.isClientSide) {
                if (level.getRandom().nextFloat() < 0.001F) {
                    convertToMadPig(pig, level);
                } else {
                    addEatPorkGoal(pig);
                }
            }
        }
    }

    private static void addEatPorkGoal(Pig pig) {
        pig.goalSelector.addGoal(0, new NormalPigEatCookedPorkGoal(pig));
    }

    private static void convertToMadPig(Pig normalPig, Level level) {
        if (level.isClientSide || !(level instanceof ServerLevel serverLevel)) {
            return;
        }

        MadPigEntity madPig = new MadPigEntity(
            org.tyrann.madpig.init.ModEntities.MAD_PIG.get(), 
            level
        );
        
        madPig.setPos(normalPig.position());
        madPig.yBodyRot = normalPig.yBodyRot;
        madPig.yHeadRot = normalPig.yHeadRot;
        madPig.setHealth(normalPig.getHealth());
        
        if (normalPig.hasCustomName()) {
            madPig.setCustomName(normalPig.getCustomName());
            madPig.setCustomNameVisible(normalPig.isCustomNameVisible());
        }
        
        serverLevel.addFreshEntity(madPig);
        normalPig.discard();
    }

    public static void triggerInfectionOnWitness(MadPigEntity attacker, LivingEntity victim, Level level) {
        if (level.isClientSide) {
            return;
        }

        List<Pig> nearbyPigs = level.getEntitiesOfClass(Pig.class,
            new AABB(attacker.blockPosition()).inflate(15.0D));

        for (Pig witnessPig : nearbyPigs) {
            if (witnessPig instanceof MadPigEntity || !witnessPig.isAlive()) {
                continue;
            }

            if (witnessPig == victim) {
                continue;
            }

            if (!hasLineOfSight(level, witnessPig, attacker)) {
                continue;
            }

            if (level.getRandom().nextFloat() < 0.03F) {
                convertToMadPig(witnessPig, level);
            }
        }
    }

    public static void tryInfectAfterEating(Pig pig, Level level) {
        if (level.isClientSide) {
            return;
        }

        if (level.getRandom().nextFloat() < 0.7F) {
            convertToMadPig(pig, level);
        }
    }

    private static boolean hasLineOfSight(Level level, Entity observer, Entity target) {
        Vec3 observerVec = new Vec3(observer.getX(), observer.getEyeY(), observer.getZ());
        Vec3 targetVec = new Vec3(target.getX(), target.getEyeY(), target.getZ());
        
        ClipContext context = new ClipContext(
            observerVec, 
            targetVec, 
            ClipContext.Block.COLLIDER, 
            ClipContext.Fluid.NONE, 
            observer
        );
        
        HitResult result = level.clip(context);
        return result.getType() == HitResult.Type.MISS || result.getLocation().distanceTo(targetVec) < 1.0;
    }
}
