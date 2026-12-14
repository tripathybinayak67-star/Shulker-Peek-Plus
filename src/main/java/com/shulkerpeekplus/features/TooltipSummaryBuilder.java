package com.shulkerpeekplus.features;

import com.shulkerpeekplus.analysis.ContainerAnalytics;
import com.shulkerpeekplus.config.PeekPlusConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class TooltipSummaryBuilder {
  private TooltipSummaryBuilder() {}

  public static List<Component> build(ItemStack containerStack, List<ItemStack> items, int capacity) {
    PeekPlusConfig cfg = PeekPlusConfig.get();
    ContainerAnalytics.ContainerReport rep = ContainerAnalytics.analyze(items, capacity, cfg.lowDurabilityThreshold);
    List<Component> lines = new ArrayList<>();

    if (rep.occupiedSlots() == 0) {
      return lines;
    }

    String title = containerStack.getHoverName().getString();
    boolean hasCustomName = containerStack.get(DataComponents.CUSTOM_NAME) != null;

    if (cfg.showResourceEquivalents) {
      StringBuilder stats = new StringBuilder();
      stats.append(rep.totalItems()).append(" items (")
          .append(String.format("%.1f", rep.stackEquivalents())).append(" stacks)");
      if (rep.enchantedItemCount() > 0) {
        stats.append(" · ").append(rep.enchantedItemCount()).append(" enchanted");
      }
      if (rep.nestedContainerCount() > 0 && cfg.showNestedDepthBadge) {
        stats.append(" · ").append(rep.nestedContainerCount()).append(" nested (+")
            .append(rep.nestedItemCount()).append(")");
      }
      lines.add(Component.literal(stats.toString()).withStyle(ChatFormatting.GRAY));

      if (!rep.blockEquivalents().isEmpty()) {
        StringBuilder eq = new StringBuilder("Equiv: ");
        int shown = 0;
        for (Map.Entry<String, Integer> e : rep.blockEquivalents().entrySet()) {
          if (shown++ > 0) eq.append(", ");
          eq.append(e.getValue()).append(" ").append(e.getKey()).append(" blk");
          if (shown >= 3) break;
        }
        lines.add(Component.literal(eq.toString()).withStyle(ChatFormatting.AQUA));
      }
    }

    if (cfg.showFoodStats && rep.totalNutrition() > 0) {
      lines.add(Component.literal(
          String.format("Rations: %d hunger · %.1f saturation", rep.totalNutrition(), rep.totalSaturation())
      ).withStyle(ChatFormatting.GREEN));
    }

    if (cfg.showFuelStats && rep.totalSmeltItems() > 0) {
      lines.add(Component.literal("Fuel: smelts " + rep.totalSmeltItems() + " items")
          .withStyle(ChatFormatting.GOLD));
    }

    if (cfg.showExplosiveStats && (rep.tntCount() > 0 || rep.endCrystalCount() > 0 || rep.rocketCount() > 0)) {
      List<String> parts = new ArrayList<>();
      if (rep.tntCount() > 0) parts.add(rep.tntCount() + " TNT");
      if (rep.endCrystalCount() > 0) parts.add(rep.endCrystalCount() + " Crystals");
      if (rep.respawnAnchorCount() > 0) parts.add(rep.respawnAnchorCount() + " Anchors");
      if (rep.rocketCount() > 0) {
        parts.add(rep.rocketCount() + " Rockets" + (rep.maxRocketFlight() > 0 ? " (F" + rep.maxRocketFlight() + ")" : ""));
      }
      lines.add(Component.literal("Payload: " + String.join(" · ", parts)).withStyle(ChatFormatting.RED));
    }

    if (cfg.showDurabilityBadges && rep.lowDurabilityCount() > 0) {
      int lowestPct = Math.round(rep.lowestDurabilityRatio() * 100f);
      lines.add(Component.literal(
          "Warning: " + rep.lowDurabilityCount() + " low-durability item(s) (min " + lowestPct + "%)"
      ).withStyle(ChatFormatting.RED));
    }

    if (cfg.showDuplicateDetector && rep.duplicateMergeableSlots() > 0) {
      lines.add(Component.literal("Tip: " + rep.duplicateMergeableSlots() + " slot(s) can be merged")
          .withStyle(ChatFormatting.DARK_AQUA));
    }

    ContainerDiffTracker.DiffSummary refDiff = ContainerDiffTracker.compareWithReference(title, items);
    if (refDiff != null) {
      String sign = refDiff.netItemDelta() >= 0 ? "+" : "";
      lines.add(Component.literal(
          "Diff vs " + refDiff.referenceTitle() + ": +" + refDiff.addedTypes()
              + " / -" + refDiff.removedTypes() + " types (" + sign + refDiff.netItemDelta() + " items)"
      ).withStyle(ChatFormatting.YELLOW));
    } else if (cfg.showSnapshotDelta && hasCustomName) {
      ContainerDiffTracker.DiffSummary delta = ContainerDiffTracker.recordAndCheckSessionDelta(title, items);
      if (delta != null && (delta.addedTypes() > 0 || delta.removedTypes() > 0)) {
        String sign = delta.netItemDelta() >= 0 ? "+" : "";
        lines.add(Component.literal(
            "Session change: +" + delta.addedTypes() + " / -" + delta.removedTypes()
                + " (" + sign + delta.netItemDelta() + ")"
        ).withStyle(ChatFormatting.LIGHT_PURPLE));
      }
    }

    if (cfg.showHotkeyFooter) {
      lines.add(Component.literal("[P] Pin  [C] Diff  [Tab] Sort  [T] Theme  [Ctrl+Shift+C] Copy")
          .withStyle(ChatFormatting.DARK_GRAY));
    }

    return lines;
  }
}
