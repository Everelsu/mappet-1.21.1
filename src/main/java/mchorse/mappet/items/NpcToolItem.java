package mchorse.mappet.items;

import mchorse.mappet.MappetConfig;
import mchorse.mappet.MappetRegistries;
import mchorse.mappet.entities.EntityNpc;
import mchorse.mappet.network.MappetNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * NPC Tool item:
 * - Right-click on a block: spawns a Mappet EntityNpc.
 * - Right-click on an EntityNpc: opens the in-game NpcEditorScreen.
 */
public class NpcToolItem extends Item {
    public NpcToolItem(Properties properties) {
        super(properties);
    }

    private boolean canUse(Player player) {
        if (player == null) return false;
        if (MappetConfig.NPCS_TOOL_ONLY_OP.get() && !player.hasPermissions(2)) return false;
        if (MappetConfig.NPCS_TOOL_ONLY_CREATIVE.get() && !player.isCreative()) return false;
        return true;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (target instanceof EntityNpc npc && this.canUse(player)) {
            if (!player.level().isClientSide && player instanceof ServerPlayer sp) {
                PacketDistributor.sendToPlayer(sp, new MappetNetwork.OpenNpcEditorPayload(npc.getId(), npc.getState().serializeNBT()));
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        return super.interactLivingEntity(stack, player, target, hand);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (!this.canUse(player)) {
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
