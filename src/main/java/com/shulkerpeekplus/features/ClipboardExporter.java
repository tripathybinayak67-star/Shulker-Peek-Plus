package com.shulkerpeekplus.features;

import com.shulkerpeekplus.analysis.ContainerAnalytics;
import com.shulkerpeekplus.config.PeekPlusConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class ClipboardExporter {
  private ClipboardExporter() {}

  public static void copyManifest(String title, List<ItemStack> stacks, int capacity) {
    Minecraft mc = Minecraft.getInstance();
    ContainerAnalytics.ContainerReport report = ContainerAnalytics.analyze(
        stacks, capacity, PeekPlusConfig.get().lowDurabilityThreshold
    );

    StringBuilder sb = new StringBuilder();
    sb.append("## ").append(title).append('\n');
    sb.append("- Occupancy: ").append(report.occupiedSlots()).append('/').append(report.totalSlots())
        .append(" (").append(report.fillPercent()).append("%)\n");
    sb.append("- Total Items: ").append(report.totalItems())
        .append(String.format(" (%.1f stacks)\n", report.stackEquivalents()));
    sb.append("- Tier: ").append(report.rarityTier().label)
        .append(" | Label: ").append(report.suggestedLabel()).append('\n');

    if (report.totalNutrition() > 0) {
      sb.append(String.format("- Food Rations: %d hunger / %.1f saturation\n",
          report.totalNutrition(), report.totalSaturation()));
    }
    if (report.totalSmeltItems() > 0) {
      sb.append("- Smelting Capacity: ").append(report.totalSmeltItems()).append(" items\n");
    }
    sb.append('\n');

    int slot = 1;
    for (ItemStack stack : stacks) {
      if (!stack.isEmpty()) {
        sb.append(String.format("%02d. %dx %s", slot, stack.getCount(), stack.getHoverName().getString()));
        String ench = ContainerAnalytics.topEnchantBadge(stack);
        if (!ench.isEmpty()) {
          sb.append(" [").append(ench).append(']');
        }
        if (stack.isDamageableItem() && stack.getMaxDamage() > 0) {
          int pct = Math.round((1.0f - (float) stack.getDamageValue() / stack.getMaxDamage()) * 100f);
          sb.append(" (").append(pct).append("% dur)");
        }
        sb.append('\n');
      }
      slot++;
    }

    mc.keyboardHandler.setClipboard(sb.toString());
    if (mc.player != null) {
      mc.player.sendOverlayMessage(Component.literal("Copied " + title + " manifest to clipboard"));
    }
  }
}
