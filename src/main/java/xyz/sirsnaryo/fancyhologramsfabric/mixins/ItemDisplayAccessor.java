package xyz.sirsnaryo.fancyhologramsfabric.mixins;

import net.minecraft.world.entity.Display.ItemDisplay;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ItemDisplay.class)
public interface ItemDisplayAccessor {
    @Invoker("setItemStack")
    void fancyHolograms$setItemStack(ItemStack itemStack);
}
