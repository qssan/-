package edu.sustech.xiangqi;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * 程序入口。
 * 先弹登录窗口，登录成功以后打开棋盘窗口；退出登录会再回到登录窗口。
 */
public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                try {
                    // 让按钮、输入框长得像 Windows 系统自带的样式
                    UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                } catch (Exception e) {
                    // 设置失败也没关系，用默认样式一样能玩
                }
                showLogin();
            }
        });
    }

    /** 显示登录窗口，登录成功后打开游戏窗口。 */
    public static void showLogin() {
        String user = LoginDialog.show();
        if (user == null) {
            System.exit(0);   // 关掉登录窗口就退出程序
            return;
        }
        GameFrame frame = new GameFrame(user);
        frame.setVisible(true);
        frame.askContinue();
    }
}
