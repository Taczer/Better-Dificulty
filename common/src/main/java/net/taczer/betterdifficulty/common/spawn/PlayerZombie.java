package net.taczer.betterdifficulty.common.spawn;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;

public final class PlayerZombie {
    private PlayerZombie() {}

    /**
     * A zombie in copies of the dead player's equipment. The copies never drop (drop chance 0): the player's real items
     * already lie where they died, so dropping the copies would duplicate them. Items the zombie picks up from the
     * ground keep vanilla behaviour and always drop.
     */
    public static void spawn(ServerPlayer deadPlayer) {
        ServerLevel level = deadPlayer.level();
        Zombie zombie = EntityType.ZOMBIE.create(level, EntitySpawnReason.EVENT);
        if (zombie == null) {
            return;
        }

        zombie.snapTo(deadPlayer.getX(), deadPlayer.getY(), deadPlayer.getZ(), deadPlayer.getYRot(), 0.0f);
        zombie.setCustomName(Component.literal(deadPlayer.getName().getString() + "'s Revenge"));
        zombie.setCustomNameVisible(true);
        zombie.setCanPickUpLoot(true);
        zombie.setPersistenceRequired();

        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = deadPlayer.getItemBySlot(slot);
            if (!stack.isEmpty()) {
                zombie.setItemSlot(slot, stack.copy());
                zombie.setDropChance(slot, 0.0f);
            }
        }

        level.addFreshEntity(zombie);
    }
}
