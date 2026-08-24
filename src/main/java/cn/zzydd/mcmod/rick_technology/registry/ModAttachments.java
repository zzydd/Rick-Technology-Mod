package cn.zzydd.mcmod.rick_technology.registry;

import cn.zzydd.mcmod.rick_technology.RickPortalTechnology;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.UUID;

/** Runtime/persistent entity state that does not belong in the legacy ForgeData compound. */
public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, RickPortalTechnology.MOD_ID);

    /** Non-persistent: prevents immediate re-entry until the entity has left the exit portal. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<UUID>> PORTAL_EXIT_LOCK =
            ATTACHMENTS.register("portal_exit_lock",
                    () -> AttachmentType.builder(() -> new UUID(0L, 0L)).build());

    /** Persistent: remembers that an entity legitimately crossed the border through a yellow portal. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ResourceLocation>> YELLOW_BORDER_PASS_DIMENSION =
            ATTACHMENTS.register("yellow_border_pass_dimension",
                    () -> AttachmentType.builder(() -> ResourceLocation.withDefaultNamespace("overworld"))
                            .serialize(ResourceLocation.CODEC)
                            .build());

    private ModAttachments() {
    }
}
