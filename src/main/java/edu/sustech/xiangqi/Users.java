package edu.sustech.xiangqi;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * 账号管理。
 *
 * <p>非常简单的做法：把「用户名|密码」一行一行存在 users.txt 里。</p>
 *
 * <p><b>注意：</b>密码是明文保存的，只适合自己练习，绝对不要用在真的网站上。
 * 这样写的好处是文件打开就能看懂，方便学习。</p>
 */
public class Users {

    /** 游客的用户名。 */
    public static final String GUEST = "游客";

    /** 账号文件：用户目录下的 .xiangqi-simple/users.txt */
    private static File accountFile() {
        File dir = new File(System.getProperty("user.home"), ".xiangqi-simple");
        return new File(dir, "users.txt");
    }

    /**
     * 登录。用户名和密码都对了才算成功，否则抛出带中文说明的异常。
     *
     * @return 注册时写的用户名（大小写以注册时为准）
     */
    public static String login(String name, String password) throws Exception {
        if (name.isEmpty() || password.isEmpty()) {
            throw new Exception("请输入用户名和密码。");
        }
        String line = findLine(name);
        if (line == null) {
            throw new Exception("这个用户名还没注册过。");
        }
        int bar = line.indexOf('|');
        String savedName = line.substring(0, bar);
        String savedPassword = line.substring(bar + 1);
        if (!savedPassword.equals(password)) {
            throw new Exception("密码不对，再试一次。");
        }
        return savedName;
    }

    /** 注册。检查一下格式，然后往文件末尾加一行。 */
    public static void register(String name, String password) throws Exception {
        if (name.length() < 2 || name.length() > 16) {
            throw new Exception("用户名长度要 2 到 16 个字。");
        }
        if (name.equals(GUEST)) {
            throw new Exception("“游客”这个名字不能用。");
        }
        if (password.length() < 4) {
            throw new Exception("密码至少 4 位。");
        }
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            boolean ok = Character.isLetterOrDigit(c) || c == '_' || c == '-';
            if (!ok) {
                throw new Exception("用户名只能用汉字、字母、数字、下划线、横线。");
            }
        }
        if (findLine(name) != null) {
            throw new Exception("这个用户名已经有人用了。");
        }

        List<String> lines = readLines();
        lines.add(name + "|" + password);
        writeLines(lines);
    }

    /** 在文件里找这个用户名那一行，找不到返回 null。 */
    private static String findLine(String name) throws IOException {
        List<String> lines = readLines();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            int bar = line.indexOf('|');
            if (bar < 0) {
                continue;
            }
            if (line.substring(0, bar).equalsIgnoreCase(name)) {
                return line;
            }
        }
        return null;
    }

    private static List<String> readLines() throws IOException {
        List<String> lines = new ArrayList<String>();
        File file = accountFile();
        if (!file.exists()) {
            return lines;
        }
        for (String line : Files.readAllLines(file.toPath(), StandardCharsets.UTF_8)) {
            if (!line.trim().isEmpty()) {
                lines.add(line.trim());
            }
        }
        return lines;
    }

    private static void writeLines(List<String> lines) throws IOException {
        File file = accountFile();
        File dir = file.getParentFile();
        if (dir != null) {
            dir.mkdirs();
        }
        Files.write(file.toPath(), lines, StandardCharsets.UTF_8);
    }
}
