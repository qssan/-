package edu.sustech.xiangqi;

import edu.sustech.xiangqi.model.PlayerSession;
import edu.sustech.xiangqi.view.ChessFrame;
import edu.sustech.xiangqi.view.LoginDialog;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * 程序入口。
 * <p>启动时先弹出登录界面；登录成功后打开棋局窗口。退出登录后会回到登录界面，
 * 因此不需要重启程序即可切换账号。</p>
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            applyLookAndFeel();
            showLogin();
        });
    }

    /** 显示登录界面，登录成功后打开棋盘窗口。 */
    public static void showLogin() {
        PlayerSession session = LoginDialog.show(null);
        if (session == null) {
            System.exit(0);
            return;
        }

        ChessFrame frame = new ChessFrame(session);
        frame.setVisible(true);
        SwingUtilities.invokeLater(frame::promptAutoSave);
    }

    private static void applyLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // 使用默认外观即可
        }
        UIManager.put("OptionPane.messageFont", new javax.swing.plaf.FontUIResource("Dialog", 0, 14));
        UIManager.put("OptionPane.buttonFont", new javax.swing.plaf.FontUIResource("Dialog", 0, 13));
    }
}
