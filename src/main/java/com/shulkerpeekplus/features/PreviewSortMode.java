package com.shulkerpeekplus.features;

import com.shulkerpeekplus.analysis.ContainerAnalytics;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public enum PreviewSortMode {
  NATIVE("Native"),
  COUNT_DESC("Count"),
  ALPHABETICAL("A-Z"),
  CATEGORY("Category"),
  RARITY_ENCHANTED("Rarity");

  public final String label;

  PreviewSortMode(String label) {
    this.label = label;
  }

  public PreviewSortMode next() {
    PreviewSortMode[] all = values();
    return all[(ordinal() + 1) % all.length];
  }

  public List<ItemStack> apply(List<ItemStack> input) {
    if (this == NATIVE || input.isEmpty()) {
      return input;
    }
    List<ItemStack> nonEmpty = new ArrayList<>();
    int emptyCount = 0;
    for (ItemStack stack : input) {
      if (stack.isEmpty()) {
        emptyCount++;
      } else {
        nonEmpty.add(stack);
      }
    }

    Comparator<ItemStack> comparator = switch (this) {
      case COUNT_DESC -> Comparator.comparingInt(ItemStack::getCount).reversed()
          .thenComparing(s -> s.getHoverName().getString(), String.CASE_INSENSITIVE_ORDER);
      case ALPHABETICAL -> Comparator.comparing((ItemStack s) -> s.getHoverName().getString(), String.CASE_INSENSITIVE_ORDER)
          .thenComparing(Comparator.comparingInt(ItemStack::getCount).reversed());
      case CATEGORY -> Comparator.comparingInt((ItemStack s) -> ContainerAnalytics.classify(s).ordinal())
          .thenComparing(s -> s.getHoverName().getString(), String.CASE_INSENSITIVE_ORDER);
      case RARITY_ENCHANTED -> Comparator.comparingInt(ContainerAnalytics::scoreStack).reversed()
          .thenComparing(Comparator.comparingInt(ItemStack::getCount).reversed());
      case NATIVE -> (a, b) -> 0;
    };

    nonEmpty.sort(comparator);
    for (int i = 0; i < emptyCount; i++) {
      nonEmpty.add(ItemStack.EMPTY);
    }
    return nonEmpty;
  }

  public static PreviewSortMode byName(String name) {
    if (name == null || name.isBlank()) {
      return NATIVE;
    }
    String key = name.trim().toUpperCase().replace('-', '_').replace(' ', '_');
    for (PreviewSortMode mode : values()) {
      if (mode.name().equals(key) || mode.label.equalsIgnoreCase(name.trim())) {
        return mode;
      }
    }
    return NATIVE;
  }
}
