package xyz.sirsnaryo.fancyhologramsfabric.mixins;

import net.minecraft.world.entity.Interaction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Interaction.class)
public interface InteractionAccessor {
    @Invoker("setWidth")
    void fancyHolograms$setWidth(float width);

    @Invoker("setHeight")
    void fancyHolograms$setHeight(float height);
}
