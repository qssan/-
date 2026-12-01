package edu.sustech.xiangqi.view;

import edu.sustech.xiangqi.auth.AuthException;
import edu.sustech.xiangqi.auth.UserStore;
import edu.sustech.xiangqi.model.PlayerSession;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.io.IOException;

/**
 * 登录 / 注册对话框。
 * <p>提供登录、注册和游客三种入口；注册用户的信息保存在本地，程序重启后仍可登录。</p>
 */
public final class LoginDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    private static final String CARD_LOGIN = "login";
    private static final String CARD_REGISTER = "register";

    private final UserStore store;
    private final String storeError;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cards = new JPanel(cardLayout);
    private final RoundButton loginTab = new RoundButton("登 录", true);
    private final RoundButton registerTab = new RoundButton("注 册");
    private final JLabel errorLabel = new JLabel(" ");
    private final RoundButton loginButton = new RoundButton("登 录", true);
    private final RoundButton registerButton = new RoundButton("创建账号", true);

    private final JTextField loginUser = new JTextField();
    private final JPasswordField loginPass = new JPasswordField();
    private final JTextField regUser = new JTextField();
    private final JPasswordField regPass = new JPasswordField();
    private final JPasswordField regConfirm = new JPasswordField();

    private PlayerSession session;

    private LoginDialog(Window owner) {
        super(owner, "中国象棋 · 登录", ModalityType.APPLICATION_MODAL);

        UserStore loaded = null;
        String error = null;
        try {
            loaded = new UserStore();
        } catch (IOException e) {
            error = "无法读取本地账号文件：" + e.getMessage();
        }
        this.store = loaded;
        this.storeError = error;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);
        setContentPane(buildContent());
        setSize(470, 588);
        setLocationRelativeTo(owner);

        getRootPane().registerKeyboardAction(
                (ActionEvent e) -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        getRootPane().setDefaultButton(loginButton);
        SwingUtilities.invokeLater(loginUser::requestFocusInWindow);
    }

    /** 显示对话框；返回登录会话，用户关闭窗口时返回 {@code null}。 */
    public static PlayerSession show(Window owner) {
        LoginDialog dialog = new LoginDialog(owner);
        dialog.setVisible(true);
        return dialog.session;
    }

    // ------------------------------------------------------------------
    // 界面
    // ------------------------------------------------------------------

    private JComponent buildContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.WINDOW_BG);

        JPanel body = new JPanel();
        body.setBackground(Theme.WINDOW_BG);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(BorderFactory.createEmptyBorder(18, 30, 20, 30));

        JPanel tabs = new JPanel(new GridLayout(1, 2, 10, 0));
        tabs.setOpaque(false);
        tabs.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        tabs.add(loginTab);
        tabs.add(registerTab);

        cards.setOpaque(false);
        cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 236));
        cards.add(buildLoginCard(), CARD_LOGIN);
        cards.add(buildRegisterCard(), CARD_REGISTER);

        errorLabel.setForeground(new Color(0xE06B5A));
        errorLabel.setFont(Theme.font(Font.PLAIN, 12));
        errorLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));

        RoundButton guest = new RoundButton("以游客身份试玩");
        guest.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        guest.addActionListener(e -> {
            session = PlayerSession.guest();
            dispose();
        });
        JPanel guestRow = new JPanel(new BorderLayout());
        guestRow.setOpaque(false);
        guestRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        guestRow.add(guest, BorderLayout.CENTER);

        JLabel hint = new JLabel("游客可以直接对局，但无法保存或读取进度。", SwingConstants.CENTER);
        hint.setFont(Theme.font(Font.PLAIN, 11));
        hint.setForeground(Theme.TEXT_MUTED);
        hint.setAlignmentX(Component.CENTER_ALIGNMENT);

        body.add(tabs);
        body.add(Box.createVerticalStrut(14));
        body.add(cards);
        body.add(Box.createVerticalStrut(6));
        body.add(errorLabel);
        body.add(Box.createVerticalStrut(6));
        body.add(guestRow);
        body.add(Box.createVerticalStrut(10));
        body.add(hint);
        body.add(Box.createVerticalGlue());

        root.add(new Banner(), BorderLayout.NORTH);
        root.add(body, BorderLayout.CENTER);

        loginTab.addActionListener(e -> showCard(CARD_LOGIN));
        registerTab.addActionListener(e -> showCard(CARD_REGISTER));

        if (storeError != null) {
            errorLabel.setText("账号系统不可用，只能以游客身份试玩。");
            loginButton.setEnabled(false);
            registerButton.setEnabled(false);
            loginTab.setEnabled(false);
            registerTab.setEnabled(false);
        }
        return root;
    }

    private JPanel buildLoginCard() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 4, 0, 4));

        styleField(loginUser);
        styleField(loginPass);

        panel.add(fieldGroup("用户名", loginUser));
        panel.add(Box.createVerticalStrut(10));
        panel.add(fieldGroup("密码", loginPass));
        panel.add(Box.createVerticalStrut(18));

        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        loginButton.addActionListener(e -> doLogin());
        panel.add(loginButton);
        return panel;
    }

    private JPanel buildRegisterCard() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(6, 4, 0, 4));

        styleField(regUser);
        styleField(regPass);
        styleField(regConfirm);

        panel.add(fieldGroup("用户名（2-16 位）", regUser));
        panel.add(Box.createVerticalStrut(8));
        panel.add(fieldGroup("密码（至少 4 位）", regPass));
        panel.add(Box.createVerticalStrut(8));
        panel.add(fieldGroup("确认密码", regConfirm));
        panel.add(Box.createVerticalStrut(14));

        registerButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        registerButton.addActionListener(e -> doRegister());
        panel.add(registerButton);
        return panel;
    }

    private JPanel fieldGroup(String label, JTextField field) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel title = new JLabel(label);
        title.setFont(Theme.font(Font.PLAIN, 11));
        title.setForeground(Theme.TEXT_MUTED);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        field.setPreferredSize(new Dimension(360, 34));

        panel.add(title);
        panel.add(Box.createVerticalStrut(4));
        panel.add(field);
        return panel;
    }

    private void styleField(JTextField field) {
        field.setBackground(new Color(0x1D1712));
        field.setForeground(Theme.TEXT);
        field.setCaretColor(Theme.GOLD);
        field.setFont(Theme.font(Font.PLAIN, 14));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.CARD_BORDER, 1, true),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
    }

    private void showCard(String card) {
        cardLayout.show(cards, card);
        boolean login = CARD_LOGIN.equals(card);
        loginTab.setPrimary(login);
        registerTab.setPrimary(!login);
        errorLabel.setText(" ");
        getRootPane().setDefaultButton(login ? loginButton : registerButton);
    }

    // ------------------------------------------------------------------
    // 业务
    // ------------------------------------------------------------------

    private void doLogin() {
        if (store == null) {
            return;
        }
        try {
            session = store.login(loginUser.getText(), loginPass.getPassword());
            dispose();
        } catch (AuthException e) {
            errorLabel.setForeground(new Color(0xE06B5A));
            errorLabel.setText(e.getMessage());
        }
    }

    private void doRegister() {
        if (store == null) {
            return;
        }
        try {
            store.register(regUser.getText(), regPass.getPassword(), regConfirm.getPassword());
            loginUser.setText(regUser.getText().trim());
            loginPass.setText("");
            regPass.setText("");
            regConfirm.setText("");
            showCard(CARD_LOGIN);
            errorLabel.setForeground(new Color(0x77C08A));
            errorLabel.setText("注册成功，请使用新账号登录。");
            loginPass.requestFocusInWindow();
        } catch (AuthException e) {
            errorLabel.setForeground(new Color(0xE06B5A));
            errorLabel.setText(e.getMessage());
        } catch (IOException e) {
            errorLabel.setForeground(new Color(0xE06B5A));
            errorLabel.setText("保存账号失败：" + e.getMessage());
        }
    }

    /** 顶部渐变横幅。 */
    private static final class Banner extends JPanel {
        private static final long serialVersionUID = 1L;

        Banner() {
            setPreferredSize(new Dimension(470, 148));
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(BorderFactory.createEmptyBorder(26, 42, 24, 30));
            setOpaque(false);

            JLabel title = new JLabel("中国象棋");
            title.setFont(Theme.titleFont(Font.BOLD, 34));
            title.setForeground(Theme.GOLD);
            title.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel en = new JLabel("X I A N G Q I   ·   C S 1 0 9");
            en.setFont(Theme.font(Font.PLAIN, 10));
            en.setForeground(Theme.TEXT_MUTED);
            en.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel desc = new JLabel("登录后可以保存并读取对局");
            desc.setFont(Theme.font(Font.PLAIN, 12));
            desc.setForeground(Theme.TEXT);
            desc.setAlignmentX(Component.LEFT_ALIGNMENT);

            add(title);
            add(Box.createVerticalStrut(4));
            add(en);
            add(Box.createVerticalStrut(12));
            add(desc);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setPaint(new GradientPaint(0, 0, new Color(0x4A3120), 0, getHeight(), new Color(0x221A13)));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(Theme.withAlpha(0xD9AE64, 70));
            g.fillRoundRect(24, 26, 6, 74, 6, 6);
            g.dispose();
            super.paintComponent(graphics);
        }
    }
}
