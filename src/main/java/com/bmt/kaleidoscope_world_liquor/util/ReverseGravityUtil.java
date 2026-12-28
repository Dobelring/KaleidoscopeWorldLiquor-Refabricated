package com.bmt.kaleidoscope_world_liquor.util;

import com.bmt.kaleidoscope_world_liquor.init.ModEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ReverseGravityUtil {
   public static final String FALL_IMMUNITY_TAG = "kwl_reverse_gravity_fall_immunity";

   private ReverseGravityUtil() {
   }

   public static boolean isActive(Entity entity) {
      if (!(entity instanceof Player player) || player.getVehicle() != null) return false;
      // Entity builds its first bounding box before LivingEntity initializes active effects.
      return player.getActiveEffectsMap() != null && player.hasEffect(ModEffects.REVERSE_GRAVITY);
   }

   public static Vec3 toWorld(Vec3 vec) {
      return new Vec3(-vec.x, -vec.y, vec.z);
   }

   public static Vec3 toLocal(Vec3 vec) {
      return toWorld(vec);
   }

   public static Vec3 toWorld(Vec3 vec, Entity entity) {
      return isActive(entity) ? toWorld(vec) : vec;
   }

   public static Vec3 toLocal(Vec3 vec, Entity entity) {
      return isActive(entity) ? toLocal(vec) : vec;
   }

   public static AABB boxToWorld(AABB box) {
      Vec3 min = toWorld(new Vec3(box.minX, box.minY, box.minZ));
      Vec3 max = toWorld(new Vec3(box.maxX, box.maxY, box.maxZ));
      return new AABB(min, max);
   }

   public static AABB boxToLocal(AABB box) {
      return boxToWorld(box);
   }

   public static AABB poseBox(AABB vanillaBox, Vec3 pos, Entity entity) {
      return !isActive(entity) ? vanillaBox : boxToWorld(vanillaBox.move(pos.reverse()).inflate(-0.01)).move(pos);
   }
}
