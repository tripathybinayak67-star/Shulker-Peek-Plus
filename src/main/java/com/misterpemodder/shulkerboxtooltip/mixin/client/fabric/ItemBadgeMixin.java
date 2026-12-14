package com.misterpemodder.shulkerboxtooltip.mixin.client.fabric;

import com.misterpemodder.shulkerboxtooltip.api.PreviewContext;
import com.misterpemodder.shulkerboxtooltip.api.ShulkerBoxTooltipApi;
import com.misterpemodder.shulkerboxtooltip.api.provider.PreviewProvider;
import com.shulkerpeekplus.analysis.ContainerAnalytics;
import com.shulkerpeekplus.config.PeekPlusConfig;
import com.shulkerpeekplus.features.ContainerSearchState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(GuiGraphicsExtractor.class)
public class ItemBadgeMixin {

  @Inject(
      method = "itemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
      at = @At("TAIL")
  )
  private void drawContainerSlotBadges(Font font, ItemStack stack, int x, int y, String countOverride, CallbackInfo ci) {
    PeekPlusConfig cfg = PeekPlusConfig.get();
    if (!cfg.showInventoryItemBadges || stack.isEmpty() || !ContainerAnalytics.isContainerItem(stack)) {
      return;
    }

    GuiGraphicsExtractor graphics = (GuiGraphicsExtractor) (Object) this;
    Minecraft mc = Minecraft.getInstance();

    if (ContainerSearchState.hasFilter() && ContainerSearchState.containerContainsMatch(stack, mc.player)) {
      graphics.outline(x, y, 16, 16, 0xFFFACC15);
    }

    PreviewContext ctx = PreviewContext.builder(stack).withOwner(mc.player).build();
    PreviewProvider provider = ShulkerBoxTooltipApi.getPreviewProviderForStackWithOverrides(stack);
    if (provider == null) {
      return;
    }

    List<ItemStack> items = provider.getInventory(ctx);
    int maxSlots = Math.max(1, provider.getInventoryMaxSize(ctx));
    int occupied = 0;
    for (ItemStack inner : items) {
      if (!inner.isEmpty()) occupied++;
    }

    if (occupied == 0) {
      graphics.fill(x + 12, y + 1, x + 15, y + 4, 0xCC94A3B8);
      graphics.fill(x + 13, y + 2, x + 14, y + 3, 0xFF0F172A);
    } else {
      float ratio = Math.min(1f, (float) occupied / maxSlots);
      int barW = Math.max(2, Math.round(12f * ratio));
      int color = cfg.theme.barColorFor(ratio);
      graphics.fill(x + 2, y + 13, x + 14, y + 15, 0xCC000000);
      graphics.fill(x + 2, y + 13, x + 2 + barW, y + 14, color);
    }
  }
}
