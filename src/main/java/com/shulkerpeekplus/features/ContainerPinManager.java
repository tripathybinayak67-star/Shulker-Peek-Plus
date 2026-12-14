package com.shulkerpeekplus.features;

import com.shulkerpeekplus.analysis.ContainerAnalytics;
import com.shulkerpeekplus.config.PeekPlusConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class ContainerPinManager {
  public record PinnedContainer(
      String title,
      int accentColor,
      List<ItemStack> items,
      ContainerAnalytics.ContainerReport report
  ) {}

  private static final List<PinnedContainer> PINNED = new ArrayList<>();

  private ContainerPinManager() {}

  public static void pin(String title, int accentColor, List<ItemStack> items, int capacity) {
    PeekPlusConfig cfg = PeekPlusConfig.get();
    List<ItemStack> snapshot = new ArrayList<>(items.size());
    for (ItemStack s : items) {
      if (!s.isEmpty()) {
        snapshot.add(s.copy());
      }
    }
    ContainerAnalytics.ContainerReport report = ContainerAnalytics.analyze(items, capacity, cfg.lowDurabilityThreshold);
    PINNED.removeIf(p -> p.title().equals(title));
    PINNED.addFirst(new PinnedContainer(title, accentColor, snapshot, report));
    while (PINNED.size() > cfg.maxPinnedContainers) {
      PINNED.removeLast();
    }
    Minecraft mc = Minecraft.getInstance();
    if (mc.player != null) {
      mc.player.sendOverlayMessage(
          Component.literal("Pinned " + title + " (" + report.occupiedSlots() + "/" + report.totalSlots() + ")")
      );
    }
  }

  public static void clearAll() {
    PINNED.clear();
    Minecraft mc = Minecraft.getInstance();
    if (mc.player != null) {
      mc.player.sendOverlayMessage(Component.literal("Cleared pinned container previews"));
    }
  }

  public static int count() {
    return PINNED.size();
  }

  public static void renderHud(GuiGraphicsExtractor graphics) {
    Minecraft mc = Minecraft.getInstance();
    if (PINNED.isEmpty() || mc.player == null) {
      return;
    }
    PeekPlusConfig cfg = PeekPlusConfig.get();
    if (cfg.combatAutoHide && (mc.player.getHealth() <= cfg.combatHealthThreshold || mc.player.hurtTime > 0)) {
      return;
    }

    PeekTheme theme = cfg.theme;
    Font font = mc.font;
    int screenW = graphics.guiWidth();
    int y = 8;

    for (PinnedContainer pin : PINNED) {
      int cols = Math.min(9, Math.max(1, pin.items().size()));
      int rows = Math.min(3, (int) Math.ceil(pin.items().size() / (double) cols));
      if (pin.items().isEmpty()) {
        cols = 5;
        rows = 1;
      }
      int panelW = Math.max(112, 10 + cols * 18);
      int headerH = 13;
      int barH = 4;
      int panelH = headerH + 6 + rows * 18 + barH + 4;
      int x = screenW - panelW - 6;

      graphics.fill(x, y, x + panelW, y + panelH, theme.panelFill);
      graphics.fill(x, y, x + panelW, y + headerH, theme.headerFill);
      graphics.outline(x, y, panelW, panelH, pin.accentColor != 0 ? pin.accentColor : theme.borderColor);

      String shortTitle = pin.title().length() > 14 ? pin.title().substring(0, 13) + "…" : pin.title();
      graphics.text(font, shortTitle, x + 4, y + 3, 0xFFFFFFFF, true);
      String occ = pin.report().occupiedSlots() + "/" + pin.report().totalSlots();
      graphics.text(font, occ, x + panelW - font.width(occ) - 4, y + 3, 0xFFCBD5E1, true);

      int slotBaseY = y + headerH + 3;
      int limit = Math.min(pin.items().size(), cols * rows);
      for (int i = 0; i < limit; i++) {
        ItemStack stack = pin.items().get(i);
        int sx = x + 5 + (i % cols) * 18;
        int sy = slotBaseY + (i / cols) * 18;
        graphics.fill(sx, sy, sx + 16, sy + 16, 0x44000000);
        graphics.item(stack, sx, sy);
        graphics.itemDecorations(font, stack, sx, sy);
      }

      int barY = y + panelH - barH - 2;
      int barW = panelW - 8;
      graphics.fill(x + 4, barY, x + 4 + barW, barY + barH, 0x66000000);
      int fillW = Math.round(barW * pin.report().fillRatio());
      if (fillW > 0) {
        graphics.fill(x + 4, barY, x + 4 + fillW, barY + barH, theme.barColorFor(pin.report().fillRatio()));
      }

      y += panelH + 6;
    }
  }
}
