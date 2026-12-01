package edu.sustech.xiangqi.view;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** 界面配色与字体，保证所有面板风格统一。 */
public final class Theme {
    public static final Color WINDOW_BG = new Color(0x171310);
    public static final Color PANEL_BG = new Color(0x241C16);
    public static final Color CARD_BG = new Color(0x30251D);
    public static final Color CARD_BORDER = new Color(0x4A3829);
    public static final Color TEXT = new Color(0xF3E8D6);
    public static final Color TEXT_MUTED = new Color(0xAF9C85);
    public static final Color GOLD = new Color(0xD9AE64);
    public static final Color GOLD_DIM = new Color(0x8C6F3F);
    public static final Color ACCENT_RED = new Color(0xC34B3E);

    public static final Color PIECE_RED = new Color(0xB3281F);
    public static final Color PIECE_BLACK = new Color(0x241F1B);
    public static final Color PIECE_FACE_LIGHT = new Color(0xFFFBF0);
    public static final Color PIECE_FACE_DARK = new Color(0xE6D3AE);
    public static final Color PIECE_RING = new Color(0x8A5B32);

    public static final Color BOARD_LIGHT = new Color(0xF1DEB5);
    public static final Color BOARD_DARK = new Color(0xDDBF88);
    public static final Color BOARD_LINE = new Color(0x7A5433);
    public static final Color BOARD_EDGE = new Color(0x68411F);
    public static final Color LEGAL_DOT = new Color(0x2F8F76);
    public static final Color CHECK = new Color(0xD2402F);

    private static final String SANS = pick(
            "Microsoft YaHei UI", "Microsoft YaHei", "PingFang SC",
            "Noto Sans CJK SC", "Source Han Sans SC", "SimHei", "Dialog");
    private static final String SERIF = pick(
            "KaiTi", "STKaiti", "SimSun", "Songti SC",
            "Noto Serif CJK SC", "Source Han Serif SC", "Serif");

    private Theme() {
    }

    private static String pick(String... candidates) {
        Set<String> available = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String candidate : candidates) {
            if (available.contains(candidate)) {
                return candidate;
            }
        }
        return candidates[candidates.length - 1];
    }

    public static Font font(int style, int size) {
        return new Font(SANS, style, size);
    }

    /** 带透明度的颜色：{@code rgb} 为 0xRRGGBB，{@code alpha} 为 0-255。 */
    public static Color withAlpha(int rgb, int alpha) {
        return new Color((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, alpha);
    }

    public static Font titleFont(int style, int size) {
        return new Font(SERIF, style, size);
    }

    /** 棋子上的汉字。 */
    public static Font pieceFont(int size) {
        return new Font(SERIF, Font.BOLD, size);
    }
}
