package mchorse.mappet.capabilities;

import mchorse.mappet.Mappet;
import mchorse.mappet.api.quests.Quests;
import mchorse.mappet.api.states.States;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

/**
 * NeoForge 1.21.1 Data Attachments replacing 1.12.2 Forge Capabilities for States and Quests.
 */
public class MappetAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Mappet.MOD_ID);

    public static final Supplier<AttachmentType<States>> STATES = ATTACHMENTS.register(
            "states",
            () -> AttachmentType.builder(() -> new States())
                    .serialize(new IAttachmentSerializer<CompoundTag, States>() {
                        @Override
                        public States read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider provider) {
                            States states = new States();
                            states.deserializeNBT(tag);
                            return states;
                        }

                        @Override
                        public CompoundTag write(States attachment, HolderLookup.Provider provider) {
                            return attachment.serializeNBT();
                        }
                    })
                    .copyOnDeath()
                    .build()
    );

    public static final Supplier<AttachmentType<Quests>> QUESTS = ATTACHMENTS.register(
            "quests",
            () -> AttachmentType.builder(() -> new Quests())
                    .serialize(new IAttachmentSerializer<CompoundTag, Quests>() {
                        @Override
                        public Quests read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider provider) {
                            Quests quests = new Quests();
                            quests.deserializeNBT(tag);
                            return quests;
                        }

                        @Override
                        public CompoundTag write(Quests attachment, HolderLookup.Provider provider) {
                            return attachment.serializeNBT();
                        }
                    })
                    .copyOnDeath()
                    .build()
    );

    public static States getStates(Entity entity) {
        return entity.getData(STATES.get());
    }

    public static Quests getQuests(Entity entity) {
        return entity.getData(QUESTS.get());
    }
}
