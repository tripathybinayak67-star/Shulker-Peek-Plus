package com.shulkerpeekplus.features;

import com.misterpemodder.shulkerboxtooltip.api.PreviewContext;
import com.misterpemodder.shulkerboxtooltip.api.ShulkerBoxTooltipApi;
import com.misterpemodder.shulkerboxtooltip.api.provider.PreviewProvider;
import com.shulkerpeekplus.analysis.ContainerAnalytics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.List;
import java.util.Locale;

public final class ContainerSearchState {
  private static boolean active = false;
  private static String query = "";

  private ContainerSearchState() {}

  public static boolean isActive() {
    return active;
  }

  public static boolean hasFilter() {
    return !query.isBlank();
  }

  public static String getQuery() {
    return query;
  }

  public static void open() {
    active = true;
  }

  public static void setQuery(String text) {
    query = text == null ? "" : text.trim();
    if (!query.isEmpty()) {
      active = true;
    }
  }

  public static void close(boolean clearQuery) {
    active = false;
    if (clearQuery) {
      query = "";
    }
  }

  public static void appendChar(String ch) {
    if (query.length() < 48) {
      query += ch;
    }
  }

  public static void backspace() {
    if (!query.isEmpty()) {
      query = query.substring(0, query.length() - 1);
    }
  }

  public static boolean matchesStack(ItemStack stack) {
    if (query.isBlank() || stack.isEmpty()) {
      return false;
    }
    return matchesStack(stack, query.toLowerCase(Locale.ROOT), 0);
  }

  public static boolean matchesStack(ItemStack stack, String needle, int depth) {
    if (stack.isEmpty() || needle.isBlank() || depth > 4) {
      return false;
    }
    if (stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(needle)) {
      return true;
    }
    String regId = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().toLowerCase(Locale.ROOT);
    if (regId.contains(needle) || regId.replace('_', ' ').contains(needle)) {
      return true;
    }
    if (enchantMatches(stack.get(DataComponents.ENCHANTMENTS), needle)
        || enchantMatches(stack.get(DataComponents.STORED_ENCHANTMENTS), needle)) {
      return true;
    }
    PotionContents potion = stack.get(DataComponents.POTION_CONTENTS);
    if (potion != null) {
      for (MobEffectInstance inst : potion.getAllEffects()) {
        String eff = inst.getEffect().unwrapKey().map(k -> k.identifier().getPath()).orElse("");
        if (eff.contains(needle) || eff.replace('_', ' ').contains(needle)) {
          return true;
        }
      }
    }
    for (ItemStack inner : ContainerAnalytics.extractDirectContents(stack)) {
      if (matchesStack(inner, needle, depth + 1)) {
        return true;
      }
    }
    return false;
  }

  private static boolean enchantMatches(ItemEnchantments ench, String needle) {
    if (ench == null || ench.isEmpty()) return false;
    for (Holder<Enchantment> holder : ench.keySet()) {
      String path = holder.unwrapKey().map(k -> k.identifier().getPath()).orElse("");
      if (path.contains(needle) || path.replace('_', ' ').contains(needle)) {
        return true;
      }
    }
    return false;
  }

  public static boolean containerContainsMatch(ItemStack containerStack, Player player) {
    if (!hasFilter() || containerStack.isEmpty()) {
      return false;
    }
    String needle = query.toLowerCase(Locale.ROOT);
    PreviewContext ctx = PreviewContext.builder(containerStack).withOwner(player).build();
    PreviewProvider provider = ShulkerBoxTooltipApi.getPreviewProviderForStackWithOverrides(containerStack);
    if (provider != null) {
      List<ItemStack> items = provider.getInventory(ctx);
      for (ItemStack item : items) {
        if (matchesStack(item, needle, 0)) {
          return true;
        }
      }
    }
    return false;
  }

  public static void renderSearchBar(GuiGraphicsExtractor graphics) {
    if (!active && !hasFilter()) {
      return;
    }
    Minecraft mc = Minecraft.getInstance();
    Font font = mc.font;
    int width = 186;
    int height = 18;
    int x = (graphics.guiWidth() - width) / 2;
    int y = 6;

    int bg = active ? 0xE6141824 : 0xB8141824;
    int border = active ? 0xFFFACC15 : 0xFF64748B;

    graphics.fill(x, y, x + width, y + height, bg);
    graphics.outline(x, y, width, height, border);

    String prefix = "Peek Search: ";
    String cursor = (active && (System.currentTimeMillis() / 500) % 2 == 0) ? "_" : "";
    String text = query.isEmpty() && !active ? "(empty)" : query + cursor;
    graphics.text(font, prefix, x + 5, y + 5, 0xFFFACC15, true);
    int prefixW = font.width(prefix);
    graphics.text(font, text, x + 5 + prefixW, y + 5, 0xFFFFFFFF, true);
  }
}
