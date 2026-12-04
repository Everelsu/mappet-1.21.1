package mchorse.mappet.items;

import mchorse.mappet.MappetConfig;
import mchorse.mappet.MappetRegistries;
import mchorse.mappet.entities.EntityNpc;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * NPC Tool item: right-click on a block to spawn a Mappet EntityNpc.
 */
public class NpcToolItem extends Item {
    public NpcToolItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (MappetConfig.NPCS_TOOL_ONLY_OP.get() && !player.hasPermissions(2)) {
            return InteractionResult.FAIL;
        }
        if (MappetConfig.NPCS_TOOL_ONLY_CREATIVE.get() && !player.isCreative()) {
            return InteractionResult.FAIL;
        }

        if (!level.isClientSide) {
            BlockPos spawnPos = context.getClickedPos().relative(context.getClickedFace());
            EntityNpc npc = MappetRegistries.NPC_ENTITY.get().create(level);
            if (npc != null) {
                npc.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, player.getYRot(), 0.0F);
                level.addFreshEntity(npc);
                player.displayClientMessage(Component.literal("Spawned Mappet NPC at " + spawnPos.toShortString()), true);
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
