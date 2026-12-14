package com.shulkerpeekplus.features;

import com.misterpemodder.shulkerboxtooltip.api.PreviewContext;
import com.misterpemodder.shulkerboxtooltip.api.provider.PreviewProvider;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

public final class HoverInteractionState {
  private static ItemStack lastHoveredStack = ItemStack.EMPTY;
  private static PreviewProvider lastProvider = null;
  private static PreviewContext lastContext = null;
  private static long lastHoverTimeMs = 0L;
  private static int scrollPage = 0;

  private HoverInteractionState() {}

  public static void recordHover(ItemStack stack, PreviewProvider provider, PreviewContext context) {
    if (!ItemStack.matches(stack, lastHoveredStack)) {
      scrollPage = 0;
    }
    lastHoveredStack = stack.copy();
    lastProvider = provider;
    lastContext = context;
    lastHoverTimeMs = System.currentTimeMillis();
  }

  public static boolean hasActiveHover() {
    return !lastHoveredStack.isEmpty()
        && lastProvider != null
        && lastContext != null
        && (System.currentTimeMillis() - lastHoverTimeMs) < 350L;
  }

  public static ItemStack getLastHoveredStack() {
    return lastHoveredStack;
  }

  @Nullable
  public static PreviewProvider getLastProvider() {
    return lastProvider;
  }

  @Nullable
  public static PreviewContext getLastContext() {
    return lastContext;
  }

  public static int getScrollPage() {
    return scrollPage;
  }

  public static void adjustScrollPage(int delta, int maxPage) {
    scrollPage = Math.clamp(scrollPage + delta, 0, Math.max(0, maxPage));
  }

  public static void reset() {
    lastHoveredStack = ItemStack.EMPTY;
    lastProvider = null;
    lastContext = null;
    scrollPage = 0;
  }
}
