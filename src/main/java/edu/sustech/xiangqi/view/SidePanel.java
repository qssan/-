package edu.sustech.xiangqi.view;

import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.Move;
import edu.sustech.xiangqi.model.PlayerSession;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;

/** 右侧信息栏：玩家、回合、状态、上一步、操作按钮与棋谱。 */
public final class SidePanel extends JPanel {
    private static final long serialVersionUID = 1L;

    /** 侧边栏按钮回调。 */
    public interface Actions {
        void onNewGame();

        void onUndo();

        void onResign();

        void onOfferDraw();

        void onSave();

        void onLoad();

        void onSignOut();
    }

    private final JLabel redNameLabel = new JLabel();
    private final JLabel blackNameLabel = new JLabel();
    private final JLabel redSubLabel = new JLabel();
    private final JLabel redTurnTag = new JLabel("行棋中");
    private final JLabel blackTurnTag = new JLabel("行棋中");
    private final JLabel statusLabel = new JLabel();
    private final JLabel lastMoveLabel = new JLabel();
    private final JLabel autoSaveLabel = new JLabel();
    private final JLabel userLabel = new JLabel();
    private final JTextArea moveArea = new JTextArea();

    private final RoundButton undoButton = new RoundButton("悔棋");
    private final RoundButton saveButton = new RoundButton("保存");
    private final RoundButton loadButton = new RoundButton("读取");

    public SidePanel(Actions actions) {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(Theme.PANEL_BG);
        setBorder(BorderFactory.createEmptyBorder(14, 14, 12, 14));
        setPreferredSize(new Dimension(320, 1));

        add(buildHeader());
        add(Box.createVerticalStrut(10));
        add(buildPlayersCard());
        add(Box.createVerticalStrut(10));
        add(buildStatusCard());
        add(Box.createVerticalStrut(10));
        add(buildButtonsCard(actions));
        add(Box.createVerticalStrut(10));
        add(buildMoveCard());
        add(Box.createVerticalStrut(8));
        add(buildFooter(actions));
    }

    // ------------------------------------------------------------------
    // 构建界面
    // ------------------------------------------------------------------

    private JComponent buildHeader() {
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel title = new JLabel("中国象棋");
        title.setFont(Theme.titleFont(Font.BOLD, 26));
        title.setForeground(Theme.GOLD);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("X I A N G Q I   ·   C S 1 0 9");
        subtitle.setFont(Theme.font(Font.PLAIN, 10));
        subtitle.setForeground(Theme.TEXT_MUTED);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        header.add(title);
        header.add(Box.createVerticalStrut(2));
        header.add(subtitle);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
        return header;
    }

    private JComponent buildPlayersCard() {
        JPanel rows = new JPanel(new GridLayout(2, 1, 0, 8));
        rows.setOpaque(false);
        rows.add(playerRow(false));
        rows.add(playerRow(true));

        JPanel card = new CardPanel();
        card.setLayout(new BorderLayout());
        card.add(rows, BorderLayout.CENTER);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 126));
        return card;
    }

    private JComponent playerRow(boolean red) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);

        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));

        JLabel name = red ? redNameLabel : blackNameLabel;
        name.setFont(Theme.font(Font.BOLD, 14));
        name.setForeground(Theme.TEXT);
        name.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sub = red ? redSubLabel : new JLabel("同一台电脑对战");
        sub.setFont(Theme.font(Font.PLAIN, 11));
        sub.setForeground(Theme.TEXT_MUTED);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);

        texts.add(name);
        texts.add(Box.createVerticalStrut(2));
        texts.add(sub);

        JPanel east = new JPanel(new BorderLayout());
        east.setOpaque(false);
        JLabel tag = red ? redTurnTag : blackTurnTag;
        tag.setFont(Theme.font(Font.BOLD, 11));
        tag.setForeground(Theme.GOLD);
        tag.setHorizontalAlignment(SwingConstants.RIGHT);
        east.add(tag, BorderLayout.NORTH);

        row.add(new Avatar(red), BorderLayout.WEST);
        row.add(texts, BorderLayout.CENTER);
        row.add(east, BorderLayout.EAST);
        return row;
    }

    private JComponent buildStatusCard() {
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        statusLabel.setFont(Theme.font(Font.BOLD, 17));
        statusLabel.setForeground(Theme.GOLD);
        statusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        lastMoveLabel.setFont(Theme.font(Font.PLAIN, 12));
        lastMoveLabel.setForeground(Theme.TEXT_MUTED);
        lastMoveLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        autoSaveLabel.setFont(Theme.font(Font.PLAIN, 11));
        autoSaveLabel.setForeground(Theme.TEXT_MUTED);
        autoSaveLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        content.add(statusLabel);
        content.add(Box.createVerticalStrut(6));
        content.add(lastMoveLabel);
        content.add(Box.createVerticalStrut(4));
        content.add(autoSaveLabel);

        JPanel card = new CardPanel();
        card.setLayout(new BorderLayout());
        card.add(content, BorderLayout.CENTER);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 104));
        return card;
    }

    private JComponent buildButtonsCard(Actions actions) {
        RoundButton newButton = new RoundButton("新游戏", true);
        RoundButton resignButton = new RoundButton("认输");
        RoundButton drawButton = new RoundButton("求和");

        newButton.addActionListener(e -> actions.onNewGame());
        undoButton.addActionListener(e -> actions.onUndo());
        saveButton.addActionListener(e -> actions.onSave());
        loadButton.addActionListener(e -> actions.onLoad());
        drawButton.addActionListener(e -> actions.onOfferDraw());
        resignButton.addActionListener(e -> actions.onResign());

        JPanel grid = new JPanel(new GridLayout(3, 2, 8, 8));
        grid.setOpaque(false);
        grid.add(newButton);
        grid.add(undoButton);
        grid.add(saveButton);
        grid.add(loadButton);
        grid.add(drawButton);
        grid.add(resignButton);

        JPanel card = new CardPanel();
        card.setLayout(new BorderLayout());
        card.add(grid, BorderLayout.CENTER);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 146));
        return card;
    }

    private JComponent buildMoveCard() {
        JLabel title = new JLabel("棋谱记录");
        title.setFont(Theme.font(Font.BOLD, 12));
        title.setForeground(Theme.TEXT_MUTED);

        moveArea.setEditable(false);
        moveArea.setOpaque(false);
        moveArea.setForeground(Theme.TEXT);
        moveArea.setFont(Theme.font(Font.PLAIN, 12));
        moveArea.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
        moveArea.setLineWrap(true);
        moveArea.setWrapStyleWord(false);

        JScrollPane scroll = new JScrollPane(moveArea);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        JPanel card = new CardPanel();
        card.setLayout(new BorderLayout(0, 8));
        card.add(title, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));
        card.setPreferredSize(new Dimension(280, 150));
        return card;
    }

    private JComponent buildFooter(Actions actions) {
        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createEmptyBorder(2, 2, 0, 2));

        userLabel.setFont(Theme.font(Font.PLAIN, 11));
        userLabel.setForeground(Theme.TEXT_MUTED);

        JLabel signOut = new JLabel("退出登录");
        signOut.setFont(Theme.font(Font.PLAIN, 11));
        signOut.setForeground(Theme.GOLD);
        signOut.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        signOut.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                actions.onSignOut();
            }
        });

        footer.add(userLabel, BorderLayout.WEST);
        footer.add(signOut, BorderLayout.EAST);
        footer.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        return footer;
    }

    // ------------------------------------------------------------------
    // 数据刷新
    // ------------------------------------------------------------------

    public void update(PlayerSession session, Board board) {
        boolean redTurn = board.isRedToMove();
        boolean over = board.getStatus().isOver();

        redNameLabel.setText(session.getDisplayName());
        redSubLabel.setText(session.isGuest() ? "游客 · 不可存档" : "注册用户 · 红方");
        blackNameLabel.setText("本地对手");

        redTurnTag.setVisible(redTurn && !over);
        blackTurnTag.setVisible(!redTurn && !over);

        String message = board.getStatusMessage();
        String text;
        Color color;
        if (over) {
            text = board.getStatus().text() + (message.isEmpty() ? "" : " · " + message);
            color = board.getStatus() == edu.sustech.xiangqi.model.GameStatus.DRAW
                    ? Theme.GOLD : Theme.ACCENT_RED;
        } else {
            text = (redTurn ? "红方行棋" : "黑方行棋");
            if ("将军".equals(message)) {
                text += " · 将军！";
                color = Theme.ACCENT_RED;
            } else {
                color = Theme.GOLD;
            }
        }
        statusLabel.setText(text);
        statusLabel.setForeground(color);

        Move last = board.getLastMove();
        lastMoveLabel.setText(last == null
                ? "上一步：尚未落子"
                : "上一步：" + last.getNotation() + "  →  " + square(last.getToRow(), last.getToCol()));

        userLabel.setText(session.isGuest() ? "游客模式 · 无法存读档" : "账号：" + session.getName());

        undoButton.setEnabled(board.getMoveCount() > 0);
        saveButton.setEnabled(!session.isGuest());
        loadButton.setEnabled(!session.isGuest());

        rebuildMoveList(board);
    }

    public void setAutoSaveHint(String text) {
        autoSaveLabel.setText(text);
    }

    private void rebuildMoveList(Board board) {
        StringBuilder sb = new StringBuilder();
        int index = 1;
        for (Move move : board.getHistory()) {
            sb.append(index++).append(". ").append(move.getNotation());
            if (move.isCapture()) {
                sb.append("  ×").append(move.getCaptured().getName());
            }
            sb.append('\n');
        }
        if (sb.length() == 0) {
            sb.append("暂无记录，红方先行。");
        }
        moveArea.setText(sb.toString());
        moveArea.setCaretPosition(moveArea.getDocument().getLength());
    }

    private static String square(int row, int col) {
        return "(" + (row + 1) + "," + (col + 1) + ")";
    }

    // ------------------------------------------------------------------
    // 内部小组件
    // ------------------------------------------------------------------

    /** 深色圆角卡片背景。 */
    private static final class CardPanel extends JPanel {
        private static final long serialVersionUID = 1L;

        CardPanel() {
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(11, 13, 11, 13));
            setAlignmentX(Component.LEFT_ALIGNMENT);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Theme.CARD_BG);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            g.setColor(Theme.CARD_BORDER);
            g.setStroke(new BasicStroke(1f));
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    /** 圆形头像，写“红/黑”表示阵营。 */
    private static final class Avatar extends JComponent {
        private static final long serialVersionUID = 1L;
        private final boolean red;

        Avatar(boolean red) {
            this.red = red;
            setPreferredSize(new Dimension(40, 40));
            setMinimumSize(new Dimension(40, 40));
            setMaximumSize(new Dimension(40, 40));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(red ? new Color(0x5B231C) : new Color(0x262019));
            g.fillOval(0, 0, 39, 39);
            g.setColor(red ? Theme.ACCENT_RED : Theme.GOLD_DIM);
            g.setStroke(new BasicStroke(1.6f));
            g.drawOval(1, 1, 37, 37);
            g.setColor(red ? new Color(0xF0C9BF) : Theme.TEXT_MUTED);
            g.setFont(Theme.titleFont(Font.BOLD, 17));
            String text = red ? "红" : "黑";
            int width = g.getFontMetrics().stringWidth(text);
            int baseline = 20 + (g.getFontMetrics().getAscent() - g.getFontMetrics().getDescent()) / 2;
            g.drawString(text, 20 - width / 2, baseline);
            g.dispose();
        }
    }
}
