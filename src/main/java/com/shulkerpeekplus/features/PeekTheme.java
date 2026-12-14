package com.shulkerpeekplus.features;

public enum PeekTheme {
  CLASSIC("Classic Shulker", 0xFF2B2338, 0xFF6B4C9A, 0xFF1D1726, 0xFF42D674, 0xFFE5B84B, 0xFFE05252, false),
  OBSIDIAN_GLASS("Obsidian Glass", 0xCC11131B, 0xFF3E4A6B, 0xDD0B0D14, 0xFF38BDF8, 0xFFF59E0B, 0xFFEF4444, true),
  FROSTED_ICE("Frosted Ice", 0xD8152432, 0xFF7DD3FC, 0xE60F1C28, 0xFF67E8F9, 0xFF93C5FD, 0xFFFCA5A5, true),
  NETHER_EMBER("Nether Ember", 0xDD221111, 0xFFB45309, 0xE6180B0B, 0xFFF97316, 0xFFFACC15, 0xFFDC2626, true),
  HIGH_CONTRAST("High Contrast", 0xFF000000, 0xFFFFFFFF, 0xFF000000, 0xFF00FF66, 0xFFFFFF00, 0xFFFF3333, true),
  VANILLA_BUNDLE("Vanilla Bundle", 0xE61B1522, 0xFF563A82, 0xF0130E18, 0xFF55FF55, 0xFFFFAA00, 0xFFFF5555, false);

  public final String displayName;
  public final int panelFill;
  public final int borderColor;
  public final int headerFill;
  public final int barLowColor;
  public final int barMidColor;
  public final int barHighColor;
  public final boolean flatBackdrop;

  PeekTheme(String displayName, int panelFill, int borderColor, int headerFill,
      int barLowColor, int barMidColor, int barHighColor, boolean flatBackdrop) {
    this.displayName = displayName;
    this.panelFill = panelFill;
    this.borderColor = borderColor;
    this.headerFill = headerFill;
    this.barLowColor = barLowColor;
    this.barMidColor = barMidColor;
    this.barHighColor = barHighColor;
    this.flatBackdrop = flatBackdrop;
  }

  public PeekTheme next() {
    PeekTheme[] all = values();
    return all[(ordinal() + 1) % all.length];
  }

  public int barColorFor(float ratio) {
    if (ratio >= 0.85f) {
      return barHighColor;
    }
    if (ratio >= 0.55f) {
      return barMidColor;
    }
    return barLowColor;
  }

  public static PeekTheme byName(String name) {
    if (name == null || name.isBlank()) {
      return CLASSIC;
    }
    String normalized = name.trim().toUpperCase().replace('-', '_').replace(' ', '_');
    for (PeekTheme theme : values()) {
      if (theme.name().equals(normalized) || theme.displayName.equalsIgnoreCase(name.trim())) {
        return theme;
      }
    }
    return CLASSIC;
  }
}
