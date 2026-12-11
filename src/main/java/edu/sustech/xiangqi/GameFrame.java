package edu.sustech.xiangqi;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionListener;

/**
 * 主窗口：左边是棋盘，右边是信息栏和按钮，上面是菜单。
 */
public class GameFrame extends JFrame {

    private static final int slotnum=4;
    private Board board = new Board();
    private BoardPanel boardPanel;

    private String user;          // 登录的用户名
    private boolean guest;        // 是不是游客

    private JLabel playerLabel = new JLabel();
    private JLabel turnLabel = new JLabel();
    private JLabel lastLabel = new JLabel();
    private JLabel hintLabel = new JLabel();
    private JLabel autoSaveLabel = new JLabel();
    private JTextArea moveArea = new JTextArea();//棋谱区
    private JButton undoButton = new JButton("悔棋");//有历史记录时才可悔棋，故要设置成字段

    /** 结束提示只弹一次，用这个标记防止重复弹窗。 */
    private boolean resultShown = false;

    public GameFrame(String user) {
        super("中国象棋 - " + user);
        this.user = user;
        this.guest = user.equals(Users.GUEST);
        this.boardPanel = new BoardPanel(board, this);//生成棋盘及下棋规则

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        add(boardPanel, BorderLayout.CENTER);//棋盘
        add(buildSidePanel(), BorderLayout.EAST);//右侧框
        setJMenuBar(buildMenuBar());//页顶菜单

        pack();
        setResizable(false);
        setLocationRelativeTo(null);

        setHint("点自己的棋子选中它，再点绿点落子。");
        refresh();
        updateAutoSaveLabel();
    }

    // ------------------------------------------------------------------
    // 界面
    // ------------------------------------------------------------------

    private JPanel buildSidePanel() {
        JPanel side = new JPanel();//右侧的面板
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBackground(new Color(0x241C16));
        side.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        side.setPreferredSize(new Dimension(286, BoardPanel.HEIGHT));

        JLabel title = new JLabel("中国象棋");
        title.setFont(new Font("Serif", Font.BOLD, 26));
        title.setForeground(new Color(0xD9AE64));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        playerLabel.setFont(new Font("Dialog", Font.PLAIN, 12));
        playerLabel.setForeground(new Color(0xAF9C85));
        playerLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        turnLabel.setFont(new Font("Dialog", Font.BOLD, 18));//当前这步信息
        turnLabel.setForeground(new Color(0xD9AE64));
        turnLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        lastLabel.setFont(new Font("Dialog", Font.PLAIN, 12));//上一步信息
        lastLabel.setForeground(new Color(0xAF9C85));
        lastLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        hintLabel.setFont(new Font("Dialog", Font.PLAIN, 12));//提示
        hintLabel.setForeground(new Color(0xC9B79C));
        hintLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        hintLabel.setPreferredSize(new Dimension(250, 42));
        hintLabel.setMinimumSize(new Dimension(250, 42));
        hintLabel.setMaximumSize(new Dimension(250, 42));

        JPanel buttons = new JPanel(new GridLayout(3, 2, 8, 8));//按钮区
        buttons.setOpaque(false);//按钮区域透明，露出父面板
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
        buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));
        buttons.add(makeButton("新游戏", e -> newGame()));
        buttons.add(undoButton);
        buttons.add(makeButton("认输", e -> resign()));
        buttons.add(makeButton("求和", e -> offerDraw()));
        buttons.add(makeButton("保存", e -> saveGame()));
        buttons.add(makeButton("读取", e -> loadGame()));
        undoButton.addActionListener(e -> undo());

        moveArea.setEditable(false);//棋谱只读，不可编辑
        moveArea.setBackground(new Color(0x2A1F17));
        moveArea.setForeground(new Color(0xF3E8D6));
        moveArea.setFont(new Font("Dialog", Font.PLAIN, 12));
        moveArea.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        moveArea.setLineWrap(true);//自动换行

        JScrollPane scroll = new JScrollPane(moveArea);//滚动面板
        scroll.setBorder(BorderFactory.createLineBorder(new Color(0x4A3829)));
        scroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        scroll.setPreferredSize(new Dimension(250, 168));
        scroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 168));

        JLabel moveTitle = new JLabel("棋谱");
        moveTitle.setFont(new Font("Dialog", Font.BOLD, 12));
        moveTitle.setForeground(new Color(0xAF9C85));
        moveTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        autoSaveLabel.setFont(new Font("Dialog", Font.PLAIN, 11));
        autoSaveLabel.setForeground(new Color(0x8C7A66));
        autoSaveLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        side.add(title);
        side.add(Box.createVerticalStrut(6));//留空
        side.add(playerLabel);
        side.add(Box.createVerticalStrut(12));
        side.add(turnLabel);//当前行棋
        side.add(Box.createVerticalStrut(6));
        side.add(lastLabel);//上一步
        side.add(Box.createVerticalStrut(6));
        side.add(hintLabel);//提示
        side.add(Box.createVerticalStrut(12));
        side.add(buttons);//按钮
        side.add(Box.createVerticalStrut(14));
        side.add(moveTitle);//棋谱标题
        side.add(Box.createVerticalStrut(4));
        side.add(scroll);//棋谱
        side.add(Box.createVerticalGlue());
        side.add(autoSaveLabel);//自动保存说明
        side.add(Box.createVerticalStrut(8));
        side.add(makeButton("退出登录", e -> signOut()));

        return side;//返回右边篮筐
    }

    private JButton makeButton(String text, ActionListener action) {
        JButton button = new JButton(text);
        button.setFont(new Font("Dialog", Font.PLAIN, 13));
        button.setFocusPainted(false);
        button.addActionListener(action);
        return button;
    }

    private JMenuBar buildMenuBar() {
        JMenuBar bar = new JMenuBar();

        JMenu game = new JMenu("游戏");
        game.add(makeMenuItem("新游戏", "control N", e -> newGame()));
        game.add(makeMenuItem("悔棋", "control Z", e -> undo()));
        game.addSeparator();
        game.add(makeMenuItem("求和", null, e -> offerDraw()));
        game.add(makeMenuItem("认输", null, e -> resign()));
        game.addSeparator();
        game.add(makeMenuItem("退出登录", null, e -> signOut()));
        game.add(makeMenuItem("退出程序", null, e -> System.exit(0)));

        JMenu save = new JMenu("存档");
        save.add(makeMenuItem("保存对局", "control S", e -> saveGame()));
        save.add(makeMenuItem("读取对局", "control O", e -> loadGame()));

        JMenu help = new JMenu("帮助");
        help.add(makeMenuItem("规则说明", null, e -> showRules()));
        help.add(makeMenuItem("关于", null, e -> showAbout()));

        bar.add(game);
        bar.add(save);
        bar.add(help);
        return bar;
    }

    private JMenuItem makeMenuItem(String text, String key, ActionListener action) {
        JMenuItem item = new JMenuItem(text);
        if (key != null) {
            item.setAccelerator(KeyStroke.getKeyStroke(key));
        }
        item.addActionListener(action);
        return item;
    }

    // ------------------------------------------------------------------
    // 刷新界面
    // ------------------------------------------------------------------

    /** 棋盘或状态变了以后，把右边的字重新写一遍。 */
    private void refresh() {
        playerLabel.setText(guest ? "游客模式（不能存读档）" : "账号：" + user);

        if (board.gameOver) {
            turnLabel.setText(board.result);
            turnLabel.setForeground(new Color(0xC34B3E));
        } else {
            String text = board.redTurn ? "红方行棋" : "黑方行棋";
            if (board.message.equals("将军")) {
                text = text + " · 将军！";
            }
            turnLabel.setText(text);
            turnLabel.setForeground(new Color(0xD9AE64));
        }

        if (board.history.isEmpty()) {
            lastLabel.setText("还没有走棋");
        } else {
            Move last = board.history.get(board.history.size() - 1);
            lastLabel.setText("上一步：" + last.text);
        }

        StringBuilder sb = new StringBuilder();//棋谱
        for (int i = 0; i < board.history.size(); i++) {
            Move m = board.history.get(i);
            sb.append(i + 1).append(". ").append(m.text);
            if (m.captured != 0) {
                sb.append("（吃").append(Board.nameOf(m.captured)).append("）");
            }
            sb.append('\n');
        }
        moveArea.setText(sb.length() == 0 ? "（还没开始）" : sb.toString());
        moveArea.setCaretPosition(moveArea.getDocument().getLength());

        undoButton.setEnabled(!board.history.isEmpty());
        boardPanel.repaint();
    }

    /** 棋盘面板用的：在最下面显示一句提示。 */
    public void setHint(String text) {
        hintLabel.setText("<html><body style='width:220px'>" + text + "</body></html>");
    }

    private void updateAutoSaveLabel() {
        autoSaveLabel.setText(guest ? "游客不会自动存档" : "每走一步都会自动存档");
    }

    /** 走完一步以后调用：刷新界面、存档、看看是不是下完了。 */
    public void afterMove() {
        refresh();
        autoSave();

        if (board.gameOver && !resultShown) {
            resultShown = true;
            String text = "对局结束：" + board.result;
            if (!board.message.isEmpty()) {
                text = text + "（" + board.message + "）";
            }
            text = text + "\n本局一共走了 " + board.history.size() + " 步。";

            Object[] options = {"再来一局", "看看棋盘"};
            int choice = JOptionPane.showOptionDialog(this, text, "对局结束",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE,
                    null, options, options[0]);
            if (choice == 0) {
                newGame();
            }
        }
    }

    // ------------------------------------------------------------------
    // 各种操作
    // ------------------------------------------------------------------

    private void newGame() {
        if (!board.history.isEmpty() && !board.gameOver) {
            int choice = JOptionPane.showConfirmDialog(this, "这局还没下完，确定重新开始吗？",
                    "新游戏", JOptionPane.YES_NO_OPTION);
            if (choice != JOptionPane.YES_OPTION) {
                return;
            }
        }
        board.reset();
        resultShown = false;
        boardPanel.clearSelection();
        refresh();
        autoSave();
        setHint("新的一局开始了，红方先行。");
    }

    private void undo() {
        if (!board.undo()) {
            setHint("现在没有可以悔的棋。");
            return;
        }
        resultShown = false;
        boardPanel.clearSelection();
        refresh();
        autoSave();
        setHint("已经悔棋一步。");
    }

    private void resign() {//认输
        if (board.gameOver) {
            return;
        }
        String side = board.redTurn ? "红方" : "黑方";
        int choice = JOptionPane.showConfirmDialog(this, side + "确定认输吗？",
                "认输", JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        board.resign(board.redTurn);
        afterMove();
    }

    private void offerDraw() {//和棋
        if (board.gameOver) {
            return;
        }
        String side = board.redTurn ? "红方" : "黑方";
        String other = board.redTurn ? "黑方" : "红方";
        int choice = JOptionPane.showConfirmDialog(this,
                side + "提出和棋，" + other + "同意吗？", "和棋", JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        board.agreeDraw();
        afterMove();
    }

    private void saveGame() {
        if (guest) {
            JOptionPane.showMessageDialog(this, "游客不能存档，先注册一个账号吧。");
            return;
        }
        Integer slot = chooseSlot(true);//选择存档
        if (slot == null) {
            return;
        }
        if (SaveFile.exists(user, slot)) {
            int choice = JOptionPane.showConfirmDialog(this,
                    slotName(slot) + " 已经有存档了，要覆盖吗？", "覆盖存档", JOptionPane.YES_NO_OPTION);
            if (choice != JOptionPane.YES_OPTION) {
                return;
            }
        }
        try {
            SaveFile.save(user, slot, board);
            JOptionPane.showMessageDialog(this, "已经保存到" + slotName(slot) + "。");
            updateAutoSaveLabel();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "保存失败：" + e.getMessage(),
                    "出错了", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void loadGame() {//读取
        if (guest) {
            JOptionPane.showMessageDialog(this, "游客不能读档，先注册一个账号吧。");
            return;
        }
        Integer slot = chooseSlot(false);
        if (slot == null) {
            return;
        }
        try {
            Board loaded = SaveFile.load(user, slot);
            board.copyFrom(loaded);
            resultShown = board.gameOver;
            boardPanel.clearSelection();
            refresh();
            autoSave();
            setHint("已经读取" + slotName(slot) + "。");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "读取失败：" + e.getMessage(),
                    "出错了", JOptionPane.WARNING_MESSAGE);
        }
    }

    /** 弹出一个小框让玩家选存档位置，取消返回 null。 */
    private Integer chooseSlot(boolean saving) {//选择存档，（保存或读取）
        String[] options = new String[slotnum];
        for (int i = 0; i < slotnum; i++) {
            options[i] = slotName(i) + "：" + describeSlot(i);
        }
        Object choice = JOptionPane.showInputDialog(this, "请选择存档位置：",
                saving ? "保存对局" : "读取对局", JOptionPane.PLAIN_MESSAGE,
                null, options, options[saving ? 1 : 0]);
        if (choice == null) {
            return null;
        }
        for (int i = 0; i < options.length; i++) {
            if (options[i].equals(choice)) {
                return i;
            }
        }
        return null;
    }

    private String slotName(int slot) {
        return slot == 0 ? "自动存档" : "存档 " + slot;
    }

    /** 存档位置的说明文字，比如"红方走，12 步"。 */
    private String describeSlot(int slot) {
        if (!SaveFile.exists(user, slot)) {
            return "空";
        }
        try {
            Board b = SaveFile.load(user, slot);
            String who = b.gameOver ? b.result : (b.redTurn ? "红方走" : "黑方走");
            return who + "，" + b.history.size() + " 步";
        } catch (Exception e) {
            return "读不出来";
        }
    }

    /** 自动存档：存到 0 号位置，失败了也不打扰玩家。 */
    private void autoSave() {
        if (guest) {
            return;
        }
        try {
            SaveFile.save(user, 0, board);
        } catch (Exception e) {
            // 存不上就算了
        }
        updateAutoSaveLabel();
    }

    /** 登录后调用：上次如果还有自动存档，问要不要接着下。 */
    public void askContinue() {
        if (guest || !SaveFile.exists(user, 0)) {
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "上次的对局还在，要接着下吗？", "继续上次对局", JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            board.copyFrom(SaveFile.load(user, 0));
            resultShown = board.gameOver;
            boardPanel.clearSelection();
            refresh();
            setHint("接着上次的对局继续。");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "自动存档读不出来：" + e.getMessage());
        }
    }

    private void signOut() {
        int choice = JOptionPane.showConfirmDialog(this, "确定退出登录吗？",
                "退出登录", JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        dispose();//关闭
        Main.showLogin();   // 回到登录窗口
    }

    // ------------------------------------------------------------------
    // 帮助
    // ------------------------------------------------------------------

    private void showRules() {
        String text =
                "中国象棋规则\n\n"
                        + "1. 红方先走，两人轮流走，每次只能动一个棋子。\n"
                        + "2. 只能走到空的地方，或者吃掉对方的棋子，不能吃自己的。\n"
                        + "3. 帅/将：九宫里横竖走一步，两个帅不能在同一条竖线上照面。\n"
                        + "4. 仕/士：九宫里斜走一步。\n"
                        + "5. 相/象：斜走两格，不能过河，象眼被堵住不能走。\n"
                        + "6. 马：走“日”字，马腿被堵住不能走。\n"
                        + "7. 车：横竖随便走，中间不能有棋子。\n"
                        + "8. 炮：走起来像车；吃子的时候必须正好隔一个棋子。\n"
                        + "9. 兵/卒：只能向前一步，过河后可以左右走，永远不会后退。\n"
                        + "10. 被将军必须应；一步都走不了就算输（将死或困毙）。";
        showText("规则说明", text);
    }

    private void showAbout() {
        String text = "中国象棋 1.0\n\n"
                + "用 Java + Swing 写的小游戏。\n"
                + "功能：完整走法规则、将军与胜负判断、登录注册、\n"
                + "存读档、合法落点提示、悔棋、自动存档。\n\n"
                + "当前玩家：" + user;
        showText("关于", text);
    }

    /** 弹一个能显示很多文字的对话框。 */
    private void showText(String title, String text) {
        JTextArea area = new JTextArea(text);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(new Font("Dialog", Font.PLAIN, 13));
        area.setBackground(new Color(0x241C16));
        area.setForeground(new Color(0xF3E8D6));
        area.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        area.setPreferredSize(new Dimension(400, 300));
        JOptionPane.showMessageDialog(this, area, title, JOptionPane.INFORMATION_MESSAGE);
    }
}
