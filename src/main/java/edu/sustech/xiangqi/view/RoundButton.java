package edu.sustech.xiangqi.view;

import javax.swing.JButton;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** 圆角按钮，带悬停与按下效果，用来统一侧边栏的视觉风格。 */
public final class RoundButton extends JButton {
    private static final long serialVersionUID = 1L;

    private boolean primary;
    private boolean hover;
    private boolean pressed;

    public RoundButton(String text) {
        this(text, false);
    }

    public RoundButton(String text, boolean primary) {
        super(text);
        this.primary = primary;
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setOpaque(false);
        setForeground(primary ? new Color(0x2A1D12) : Theme.TEXT);
        setFont(Theme.font(primary ? Font.BOLD : Font.PLAIN, 13));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setPreferredSize(new Dimension(120, 34));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hover = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = false;
                pressed = false;
                repaint();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                pressed = true;
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                pressed = false;
                repaint();
            }
        });
    }

    public void setPrimary(boolean primary) {
        this.primary = primary;
        setFont(Theme.font(primary ? Font.BOLD : Font.PLAIN, 13));
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int width = getWidth();
        int height = getHeight();
        int arc = 12;

        Color fill;
        Color border;
        if (!isEnabled()) {
            fill = new Color(0x2A211A);
            border = new Color(0x3A2E24);
        } else if (primary) {
            fill = pressed ? Theme.GOLD_DIM : (hover ? new Color(0xEBC77F) : Theme.GOLD);
            border = new Color(0xB98F45);
        } else {
            fill = pressed ? new Color(0x2B211A) : (hover ? new Color(0x46352A) : new Color(0x362A21));
            border = hover ? Theme.GOLD_DIM : Theme.CARD_BORDER;
        }

        g.setColor(fill);
        g.fillRoundRect(0, 0, width - 1, height - 1, arc, arc);
        g.setColor(border);
        g.setStroke(new BasicStroke(1.2f));
        g.drawRoundRect(0, 0, width - 1, height - 1, arc, arc);
        g.dispose();

        setForeground(isEnabled()
                ? (primary ? new Color(0x2A1D12) : Theme.TEXT)
                : new Color(0x6E6053));
        super.paintComponent(graphics);
    }
}
