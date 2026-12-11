package edu.sustech.xiangqi;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.GridLayout;

/**
 * 登录窗口。
 *
 * 弹一个带两个输入框的小对话框，
 * 下面三个按钮分别是「登录」「注册」「游客试玩」
 */
public class LoginDialog {

    /**
     * 显示登录框
     * return 登录成功的用户名；游客返回 GUEST；关掉窗口返回 null
     */
    public static String show()//返回用户名
    {
        JTextField nameField = new JTextField(12);
        JPasswordField passwordField = new JPasswordField(12);

        JPanel panel = new JPanel(new GridLayout(2, 2, 6, 10));
        panel.add(new JLabel("用户名："));
        panel.add(nameField);
        panel.add(new JLabel("密码："));
        panel.add(passwordField);

        String[] buttons = {"登录", "注册", "游客试玩"};

        while (true) {
            int choice = JOptionPane.showOptionDialog(null, panel, "中国象棋 - 登录", JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, buttons, buttons[0]);
//看玩家选择了登录，注册，还是游客试玩
            if (choice == JOptionPane.CLOSED_OPTION) {
                return null;   // 玩家关了窗口
            }

            String name = nameField.getText().trim();
            String password = null;
            try {
                password = new String(passwordField.getPassword());
            } catch (Exception e) {
                throw new RuntimeException(e);
            }

            if (choice == 2) {//游客
                return Users.GUEST;
            }

            if (choice == 1) {
                // 注册
                try {
                    Users.register(name, password);
                    JOptionPane.showMessageDialog(null, "注册成功，现在点“登录”。");
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(null, e.getMessage(),
                            "注册失败", JOptionPane.WARNING_MESSAGE);
                }
                passwordField.setText("");
                continue;
            }

            // 登录
            try {
                // 登录成功就返回注册时写的用户名
                return Users.login(name, password);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null, e.getMessage(),
                        "登录失败", JOptionPane.WARNING_MESSAGE);
                passwordField.setText("");
            }
        }
    }
}