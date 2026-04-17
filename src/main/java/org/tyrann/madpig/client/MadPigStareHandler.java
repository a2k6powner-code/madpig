package org.tyrann.madpig.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.tyrann.madpig.Madpig;
import org.tyrann.madpig.entity.MadPigEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@OnlyIn(Dist.CLIENT)
public class MadPigStareHandler {
    
    private static final Map<UUID, Long> stareStartTimeMap = new HashMap<>();
    private static final double VIEW_ANGLE_DEGREES = 20.0;
    private static final long STARE_DURATION_MS = 5000; // 5秒

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }

        Vec3 playerEyePos = mc.player.getEyePosition(event.getPartialTick());
        Vec3 playerLookVec = mc.player.getViewVector(event.getPartialTick()).normalize();

        AABB searchBox = mc.player.getBoundingBox().inflate(32.0D);
        
        for (Entity entity : mc.level.getEntities(mc.player, searchBox)) {
            if (entity instanceof MadPigEntity madPig) {
                handleMadPigStare(madPig, playerEyePos, playerLookVec, mc.player.getYRot());
            }
        }
    }

    private static void handleMadPigStare(MadPigEntity madPig, Vec3 playerEyePos, 
                                          Vec3 playerLookVec, float playerYaw) {
        UUID pigId = madPig.getUUID();
        Vec3 pigPos = madPig.getPosition(Minecraft.getInstance().getPartialTick());
        
        Vec3 toPig = pigPos.subtract(playerEyePos).normalize();
        double angleToPig = Math.acos(playerLookVec.dot(toPig)) * (180.0 / Math.PI);

        if (angleToPig <= VIEW_ANGLE_DEGREES / 2.0 && hasLineOfSightTo(madPig)) {
            long currentTime = System.currentTimeMillis();
            
            if (!stareStartTimeMap.containsKey(pigId)) {
                stareStartTimeMap.put(pigId, currentTime);
            } else {
                long startTime = stareStartTimeMap.get(pigId);
                long elapsed = currentTime - startTime;
                
                if (elapsed >= STARE_DURATION_MS) {
                    madPig.setCustomStareTarget(true);
                }
            }
        } else {
            stareStartTimeMap.remove(pigId);
            madPig.setCustomStareTarget(false);
        }
    }

    private static boolean hasLineOfSightTo(MadPigEntity madPig) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return false;
        }
        
        return mc.player.hasLineOfSight(madPig);
    }

    public static void clearStareData() {
        stareStartTimeMap.clear();
    }
}
