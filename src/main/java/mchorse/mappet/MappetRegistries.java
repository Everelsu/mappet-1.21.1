package mchorse.mappet;

import mchorse.mappet.blocks.ConditionModelBlock;
import mchorse.mappet.blocks.EmitterBlock;
import mchorse.mappet.blocks.RegionBlock;
import mchorse.mappet.blocks.TriggerBlock;
import mchorse.mappet.entities.EntityNpc;
import mchorse.mappet.items.NpcToolItem;
import mchorse.mappet.tile.ConditionModelBlockEntity;
import mchorse.mappet.tile.EmitterBlockEntity;
import mchorse.mappet.tile.RegionBlockEntity;
import mchorse.mappet.tile.TriggerBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Central NeoForge 1.21.1 DeferredRegister definitions for Mappet blocks, items, block entities, entities, and creative tab.
 */
public class MappetRegistries {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Mappet.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Mappet.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Mappet.MOD_ID);
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, Mappet.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Mappet.MOD_ID);

    /* Blocks */
    public static final DeferredBlock<EmitterBlock> EMITTER_BLOCK = BLOCKS.register(
            "emitter", () -> new EmitterBlock(BlockBehaviour.Properties.of().strength(-1.0F, 3600000.0F).noLootTable()));
    public static final DeferredBlock<TriggerBlock> TRIGGER_BLOCK = BLOCKS.register(
            "trigger", () -> new TriggerBlock(BlockBehaviour.Properties.of().dynamicShape().strength(-1.0F, 3600000.0F).noLootTable()));
    public static final DeferredBlock<RegionBlock> REGION_BLOCK = BLOCKS.register(
            "region", () -> new RegionBlock(BlockBehaviour.Properties.of().strength(-1.0F, 3600000.0F).noLootTable()));
    public static final DeferredBlock<ConditionModelBlock> CONDITION_MODEL_BLOCK = BLOCKS.register(
            "condition_model", () -> new ConditionModelBlock(BlockBehaviour.Properties.of().strength(-1.0F, 3600000.0F).noLootTable()));

    /* Items */
    public static final DeferredItem<BlockItem> EMITTER_ITEM = ITEMS.registerSimpleBlockItem(EMITTER_BLOCK);
    public static final DeferredItem<BlockItem> TRIGGER_ITEM = ITEMS.registerSimpleBlockItem(TRIGGER_BLOCK);
    public static final DeferredItem<BlockItem> REGION_ITEM = ITEMS.registerSimpleBlockItem(REGION_BLOCK);
    public static final DeferredItem<BlockItem> CONDITION_MODEL_ITEM = ITEMS.registerSimpleBlockItem(CONDITION_MODEL_BLOCK);
    public static final DeferredItem<NpcToolItem> NPC_TOOL = ITEMS.register(
            "npc_tool", () -> new NpcToolItem(new Item.Properties().stacksTo(1)));

    /* Block Entities */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EmitterBlockEntity>> EMITTER_BE =
            BLOCK_ENTITIES.register("emitter", () -> BlockEntityType.Builder.of(EmitterBlockEntity::new, EMITTER_BLOCK.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TriggerBlockEntity>> TRIGGER_BE =
            BLOCK_ENTITIES.register("trigger", () -> BlockEntityType.Builder.of(TriggerBlockEntity::new, TRIGGER_BLOCK.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RegionBlockEntity>> REGION_BE =
            BLOCK_ENTITIES.register("region", () -> BlockEntityType.Builder.of(RegionBlockEntity::new, REGION_BLOCK.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ConditionModelBlockEntity>> CONDITION_MODEL_BE =
            BLOCK_ENTITIES.register("condition_model", () -> BlockEntityType.Builder.of(ConditionModelBlockEntity::new, CONDITION_MODEL_BLOCK.get()).build(null));

    /* Entities */
    public static final DeferredHolder<EntityType<?>, EntityType<EntityNpc>> NPC_ENTITY =
            ENTITIES.register("npc", () -> EntityType.Builder.of(EntityNpc::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(10)
                    .build("npc"));

    /* Creative Tab */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAPPET_TAB =
            CREATIVE_TABS.register("mappet", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.mappet"))
                    .icon(() -> new ItemStack(NPC_TOOL.get()))
                    .displayItems((params, output) -> {
                        output.accept(NPC_TOOL.get());
                        output.accept(EMITTER_ITEM.get());
                        output.accept(TRIGGER_ITEM.get());
                        output.accept(REGION_ITEM.get());
                        output.accept(CONDITION_MODEL_ITEM.get());
                    })
                    .build());

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        ENTITIES.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);
        modEventBus.addListener(MappetRegistries::onEntityAttributes);
    }

    private static void onEntityAttributes(EntityAttributeCreationEvent event) {
        event.put(NPC_ENTITY.get(), EntityNpc.createAttributes().build());
    }
}
