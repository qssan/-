package edu.sustech.xiangqi.view;

import edu.sustech.xiangqi.Main;
import edu.sustech.xiangqi.controller.ChessController;
import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.PlayerSession;
import edu.sustech.xiangqi.persist.SaveException;
import edu.sustech.xiangqi.persist.SaveManager;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

/**
 * 主窗口：棋盘 + 右侧信息栏 + 菜单栏 + 底部提示。
 * <p>负责把用户操作转成对 {@link Board} 的调用，并在局面变化后刷新界面、自动存档、提示胜负。</p>
 */
public final class ChessFrame extends JFrame
        implements SidePanel.Actions, ChessController.Listener {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final PlayerSession session;
    private final Board board;
    private final SaveManager saveManager;
    private final BoardPanel boardPanel;
    private final SidePanel sidePanel;
    private final ChessController controller;
    private final JLabel hintLabel = new JLabel();

    private boolean resultShown;

    public ChessFrame(PlayerSession session) {
        super("中国象棋 — " + session.getDisplayName());
        this.session = session;
        this.board = new Board();
        this.saveManager = new SaveManager();
        this.boardPanel = new BoardPanel(board);
        this.sidePanel = new SidePanel(this);
        this.controller = new ChessController(board, boardPanel, this);

        boardPanel.addMouseListener(controller);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setContentPane(buildContent());
        setJMenuBar(buildMenuBar());
        installShortcuts();
        pack();
        setResizable(false);
        setLocationRelativeTo(null);

        refreshAll();
        updateAutoSaveHint();
    }

    // ------------------------------------------------------------------
    // 界面搭建
    // ------------------------------------------------------------------

    private JComponent buildContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.WINDOW_BG);

        JPanel boardHolder = new JPanel(new GridBagLayout());
        boardHolder.setBackground(Theme.WINDOW_BG);
        boardHolder.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 6));
        boardHolder.add(boardPanel);

        JPanel sideHolder = new JPanel(new BorderLayout());
        sideHolder.setBackground(Theme.PANEL_BG);
        sideHolder.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, Theme.CARD_BORDER));
        sideHolder.add(sidePanel, BorderLayout.CENTER);

        root.add(boardHolder, BorderLayout.CENTER);
        root.add(sideHolder, BorderLayout.EAST);
        root.add(buildStatusBar(), BorderLayout.SOUTH);
        return root;
    }

    private JComponent buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Theme.PANEL_BG);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.CARD_BORDER),
                BorderFactory.createEmptyBorder(6, 12, 6, 12)));

        hintLabel.setText("左键选中棋子，再点击落点落子 · 右键取消选择");
        hintLabel.setFont(Theme.font(Font.PLAIN, 11));
        hintLabel.setForeground(Theme.TEXT_MUTED);

        JLabel version = new JLabel("CS109 · Xiangqi 1.0");
        version.setFont(Theme.font(Font.PLAIN, 11));
        version.setForeground(new Color(0x7E6F5E));

        bar.add(hintLabel, BorderLayout.WEST);
        bar.add(version, BorderLayout.EAST);
        return bar;
    }

    private JMenuBar buildMenuBar() {
        JMenuBar bar = new JMenuBar();
        bar.setBackground(Theme.PANEL_BG);
        bar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.CARD_BORDER));

        JMenu game = menu("对局");
        game.add(menuItem("新游戏", KeyEvent.VK_N, this::startNewGame));
        game.add(menuItem("悔棋", KeyEvent.VK_Z, this::undo));
        game.addSeparator();
        game.add(menuItem("求和", 0, this::offerDraw));
        game.add(menuItem("认输", 0, this::resign));
        game.addSeparator();
        game.add(menuItem("退出登录", 0, this::signOut));
        game.add(menuItem("退出程序", 0, () -> System.exit(0)));

        JMenu save = menu("存档");
        save.add(menuItem("保存对局", KeyEvent.VK_S, this::saveGame));
        save.add(menuItem("读取对局", KeyEvent.VK_O, this::loadGame));

        JMenu help = menu("帮助");
        help.add(menuItem("规则说明", 0, this::showRules));
        help.add(menuItem("关于", 0, this::showAbout));

        bar.add(game);
        bar.add(save);
        bar.add(help);
        return bar;
    }

    private JMenu menu(String text) {
        JMenu menu = new JMenu(text);
        menu.setFont(Theme.font(Font.PLAIN, 13));
        menu.setForeground(Theme.TEXT);
        return menu;
    }

    private JMenuItem menuItem(String text, int shortcutKey, Runnable action) {
        JMenuItem item = new JMenuItem(text);
        item.setFont(Theme.font(Font.PLAIN, 13));
        item.setForeground(Theme.TEXT);
        item.setBackground(Theme.PANEL_BG);
        if (shortcutKey != 0) {
            item.setAccelerator(KeyStroke.getKeyStroke(shortcutKey, InputEvent.CTRL_DOWN_MASK));
        }
        item.addActionListener(e -> action.run());
        return item;
    }

    private void installShortcuts() {
        bind(KeyEvent.VK_N, this::startNewGame);
        bind(KeyEvent.VK_Z, this::undo);
        bind(KeyEvent.VK_S, this::saveGame);
        bind(KeyEvent.VK_O, this::loadGame);
    }

    private void bind(int keyCode, Runnable action) {
        getRootPane().registerKeyboardAction(e -> action.run(),
                KeyStroke.getKeyStroke(keyCode, InputEvent.CTRL_DOWN_MASK),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    // ------------------------------------------------------------------
    // 状态刷新
    // ------------------------------------------------------------------

    private void refreshAll() {
        sidePanel.update(session, board);
        boardPanel.repaint();
    }

    private void updateAutoSaveHint() {
        sidePanel.setAutoSaveHint(session.isGuest()
                ? "游客模式 · 不自动存档"
                : "自动存档已开启（每步保存）");
    }

    private void hint(String text) {
        hintLabel.setText(text);
    }

    private void autoSave() {
        if (session.isGuest()) {
            sidePanel.setAutoSaveHint("游客模式 · 不自动存档");
            return;
        }
        boolean ok = saveManager.autoSave(session.getName(), board);
        sidePanel.setAutoSaveHint(ok
                ? "已自动存档 " + LocalTime.now().format(TIME_FORMAT)
                : "自动存档失败，请检查磁盘权限");
    }

    private void checkGameOver() {
        if (!board.getStatus().isOver() || resultShown) {
            return;
        }
        resultShown = true;
        controller.clearSelection();

        String detail = board.getStatusMessage();
        String message = board.getStatus().text()
                + (detail.isEmpty() ? "" : "（" + detail + "）")
                + "\n本局共 " + board.getMoveCount() + " 步。";

        Object[] options = {"新游戏", "查看棋盘"};
        int choice = JOptionPane.showOptionDialog(this, message, "对局结束",
                JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE,
                null, options, options[0]);
        if (choice == 0) {
            startNewGame();
        }
    }

    // ------------------------------------------------------------------
    // 入口：从上次自动存档继续
    // ------------------------------------------------------------------

    /** 窗口显示后调用：如果该账号有自动存档，询问是否继续。 */
    public void promptAutoSave() {
        updateAutoSaveHint();
        if (session.isGuest() || !saveManager.hasAutoSave(session.getName())) {
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "检测到上次的自动存档，是否继续上次的对局？",
                "继续对局", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (choice == JOptionPane.YES_OPTION) {
            try {
                applyBoard(saveManager.load(session.getName(), SaveManager.AUTO_SLOT));
                hint("已恢复上次对局。");
            } catch (SaveException e) {
                JOptionPane.showMessageDialog(this,
                        "自动存档无法读取：" + e.getMessage(),
                        "读取失败", JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    // ------------------------------------------------------------------
    // SidePanel.Actions
    // ------------------------------------------------------------------

    @Override
    public void onNewGame() {
        startNewGame();
    }

    @Override
    public void onUndo() {
        undo();
    }

    @Override
    public void onResign() {
        resign();
    }

    @Override
    public void onOfferDraw() {
        offerDraw();
    }

    @Override
    public void onSave() {
        saveGame();
    }

    @Override
    public void onLoad() {
        loadGame();
    }

    @Override
    public void onSignOut() {
        signOut();
    }

    // ------------------------------------------------------------------
    // 对局操作
    // ------------------------------------------------------------------

    private void startNewGame() {
        if (board.getMoveCount() > 0 && !board.getStatus().isOver()) {
            if (!confirm("开始新游戏", "当前对局尚未结束，确定重新开始吗？")) {
                return;
            }
        }
        board.reset();
        controller.clearSelection();
        resultShown = false;
        refreshAll();
        autoSave();
        hint("新对局开始，红方先行。");
    }

    private void undo() {
        if (!board.undo()) {
            hint("现在还没有可以悔的棋步。");
            return;
        }
        controller.clearSelection();
        resultShown = false;
        refreshAll();
        autoSave();
        hint("已悔棋一步。");
    }

    private void resign() {
        if (board.getStatus().isOver()) {
            return;
        }
        boolean red = board.isRedToMove();
        if (!confirm("认输", (red ? "红方" : "黑方") + "确定认输吗？")) {
            return;
        }
        board.resign(red);
        onGameChanged();
    }

    private void offerDraw() {
        if (board.getStatus().isOver()) {
            return;
        }
        boolean red = board.isRedToMove();
        boolean agree = confirm("和棋",
                (red ? "红方" : "黑方") + "提出和棋，"
                        + (red ? "黑方" : "红方") + "是否同意？");
        if (!agree) {
            hint("和棋请求被拒绝，对局继续。");
            return;
        }
        board.agreeDraw();
        onGameChanged();
    }

    private void saveGame() {
        if (session.isGuest()) {
            message("游客模式无法保存对局。\n请退出登录后注册账号，即可使用存读档功能。");
            return;
        }
        Integer slot = SaveSlotDialog.pick(this, SaveSlotDialog.Mode.SAVE,
                session.getName(), saveManager);
        if (slot == null) {
            return;
        }
        try {
            saveManager.save(session.getName(), slot, board);
            hint("已保存到" + (slot == 0 ? "自动存档" : "存档位 " + slot) + "。");
            updateAutoSaveHint();
        } catch (SaveException e) {
            message("保存失败：" + e.getMessage());
        }
    }

    private void loadGame() {
        if (session.isGuest()) {
            message("游客模式无法读取存档。\n请退出登录后注册账号，即可使用存读档功能。");
            return;
        }
        Integer slot = SaveSlotDialog.pick(this, SaveSlotDialog.Mode.LOAD,
                session.getName(), saveManager);
        if (slot == null) {
            return;
        }
        try {
            applyBoard(saveManager.load(session.getName(), slot));
            hint("已读取" + (slot == 0 ? "自动存档" : "存档位 " + slot) + "。");
            autoSave();
        } catch (SaveException e) {
            message("读取失败：" + e.getMessage() + "\n存档文件可能已损坏或被修改。");
            refreshAll();
        }
    }

    private void applyBoard(Board loaded) {
        board.loadSnapshot(loaded.snapshot(), loaded.isRedToMove(),
                loaded.getStatus(), loaded.getStatusMessage(),
                new ArrayList<>(loaded.getHistory()));
        controller.clearSelection();
        resultShown = loaded.getStatus().isOver();
        refreshAll();
        if (loaded.getStatus().isOver()) {
            hint("该存档中的对局已经结束。");
        }
    }

    private void signOut() {
        if (!confirm("退出登录", "确定退出当前账号并返回登录界面吗？")) {
            return;
        }
        dispose();
        Main.showLogin();
    }

    // ------------------------------------------------------------------
    // ChessController.Listener
    // ------------------------------------------------------------------

    @Override
    public void onGameChanged() {
        refreshAll();
        autoSave();
        checkGameOver();
    }

    @Override
    public void onIllegalMove(String message) {
        hint(message);
    }

    // ------------------------------------------------------------------
    // 对话框
    // ------------------------------------------------------------------

    private boolean confirm(String title, String message) {
        int choice = JOptionPane.showConfirmDialog(this, message, title,
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        return choice == JOptionPane.YES_OPTION;
    }

    private void message(String text) {
        JOptionPane.showMessageDialog(this, text, "提示", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showRules() {
        String text = """
                中国象棋基本规则

                1. 红方先行，双方轮流走棋，每回合只能移动一枚棋子。
                2. 棋子只能走到空点或吃掉对方棋子，不能落在己方棋子上。
                3. 将/帅每次走一格，不能走出九宫；双方将帅不能在同一列无遮挡地照面。
                4. 仕/士斜走一格，不能走出九宫。
                5. 相/象斜走两格，不能过河，象眼被堵时不能走。
                6. 马走“日”字，马腿被堵时不能走。
                7. 车沿横线或竖线直行，路径上不能有棋子。
                8. 炮走直线，吃子时必须隔一个棋子（炮架）。
                9. 兵/卒只能向前一格，过河后可以左右走一格，不能后退。
                10. 被将军时必须应将；无法应将即为将死。
                11. 轮到走棋的一方没有任何合法走法时判负（将死或将死之外的困毙）。
                12. 双方可以协议和棋，也可以主动认输。
                """;
        JLabel label = new JLabel("<html><body style='width:420px'>"
                + text.replace("\n", "<br>") + "</body></html>");
        label.setFont(Theme.font(Font.PLAIN, 13));
        JOptionPane.showMessageDialog(this, label, "规则说明", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showAbout() {
        String text = "中国象棋 Xiangqi 1.0\n\n"
                + "CS109 计算机程序设计基础 课程项目\n"
                + "Java Swing 实现：完整走法规则、将军与胜负判定、\n"
                + "多用户登录、存读档、合法落点高亮、悔棋与自动存档。\n\n"
                + "当前账号：" + session.getDisplayName();
        JOptionPane.showMessageDialog(this, text, "关于", JOptionPane.INFORMATION_MESSAGE);
    }
}
