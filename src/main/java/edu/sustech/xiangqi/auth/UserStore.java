package edu.sustech.xiangqi.auth;

import edu.sustech.xiangqi.model.PlayerSession;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 用户账号存储。
 * <p>账号保存在 {@code ~/.xiangqi/users.txt}，因此程序关闭再打开后仍可登录。
 * 密码使用 PBKDF2-HMAC-SHA256 加盐哈希，文件里不保存明文。</p>
 */
public final class UserStore {
    private static final int ITERATIONS = 120_000;
    private static final int KEY_LENGTH = 256;
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";

    private final Path file;
    private final Map<String, Account> accounts = new LinkedHashMap<>();

    private static final class Account {
        String name;
        String salt;
        String hash;

        Account(String name, String salt, String hash) {
            this.name = name;
            this.salt = salt;
            this.hash = hash;
        }
    }

    public UserStore() throws IOException {
        this(defaultFile());
    }

    public UserStore(Path file) throws IOException {
        this.file = file;
        load();
    }

    public static Path defaultFile() {
        String override = System.getProperty("xiangqi.home");
        Path base = override != null && !override.isBlank()
                ? Paths.get(override)
                : Paths.get(System.getProperty("user.home"), ".xiangqi");
        return base.resolve("users.txt");
    }

    // ------------------------------------------------------------------
    // 对外接口
    // ------------------------------------------------------------------

    public boolean exists(String username) {
        return accounts.containsKey(key(username));
    }

    /** 注册新账号。用户名重复、格式不合法时抛出 {@link AuthException}。 */
    public void register(String username, char[] password, char[] confirm)
            throws AuthException, IOException {
        String name = username == null ? "" : username.trim();
        validateUsername(name);
        validatePassword(password);
        if (password == null || confirm == null || !java.util.Arrays.equals(password, confirm)) {
            throw new AuthException("两次输入的密码不一致。");
        }
        if (exists(name)) {
            throw new AuthException("用户名“" + name + "”已被注册，请换一个。");
        }

        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        String hash = hash(password, salt);
        accounts.put(key(name), new Account(name, Base64.getEncoder().encodeToString(salt), hash));
        save();
        java.util.Arrays.fill(password, '\0');
        java.util.Arrays.fill(confirm, '\0');
    }

    /** 校验用户名和密码。 */
    public PlayerSession login(String username, char[] password) throws AuthException {
        String name = username == null ? "" : username.trim();
        if (name.isEmpty() || password == null || password.length == 0) {
            throw new AuthException("请输入用户名和密码。");
        }
        Account account = accounts.get(key(name));
        if (account == null) {
            throw new AuthException("用户名不存在，请先注册。");
        }
        byte[] salt = Base64.getDecoder().decode(account.salt);
        String expected = hash(password, salt);
        java.util.Arrays.fill(password, '\0');
        if (!constantTimeEquals(expected, account.hash)) {
            throw new AuthException("密码错误，请重新输入。");
        }
        return PlayerSession.user(account.name);
    }

    public static void validateUsername(String name) throws AuthException {
        if (name == null || name.isEmpty()) {
            throw new AuthException("用户名不能为空。");
        }
        if (name.length() < 2 || name.length() > 16) {
            throw new AuthException("用户名长度需为 2-16 个字符。");
        }
        for (int i = 0; i < name.length(); i++) {
            char ch = name.charAt(i);
            boolean ok = Character.isLetterOrDigit(ch) || ch == '_' || ch == '-';
            if (!ok) {
                throw new AuthException("用户名只能包含汉字、字母、数字、下划线或横线。");
            }
        }
    }

    public static void validatePassword(char[] password) throws AuthException {
        if (password == null || password.length < 4) {
            throw new AuthException("密码至少需要 4 个字符。");
        }
        if (password.length > 64) {
            throw new AuthException("密码不能超过 64 个字符。");
        }
    }

    // ------------------------------------------------------------------
    // 文件读写
    // ------------------------------------------------------------------

    private void load() throws IOException {
        if (!Files.exists(file)) {
            return;
        }
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split("\\|", -1);
            if (parts.length < 3) {
                continue;
            }
            accounts.put(key(parts[0]), new Account(parts[0], parts[1], parts[2]));
        }
    }

    private void save() throws IOException {
        Path parent = file.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        List<String> lines = new ArrayList<>();
        lines.add("# Xiangqi accounts v1 : name|salt|hash");
        for (Account account : accounts.values()) {
            lines.add(account.name + "|" + account.salt + "|" + account.hash);
        }
        Path tmp = Files.createTempFile(parent, "users", ".tmp");
        Files.write(tmp, lines, StandardCharsets.UTF_8);
        try {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static String key(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }

    private static String hash(char[] password, byte[] salt) throws AuthException {
        try {
            PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, KEY_LENGTH);
            SecretKeyFactory factory = SecretKeyFactory.getInstance(ALGORITHM);
            byte[] encoded = factory.generateSecret(spec).getEncoded();
            spec.clearPassword();
            return Base64.getEncoder().encodeToString(encoded);
        } catch (Exception e) {
            throw new AuthException("密码加密失败：" + e.getMessage());
        }
    }

    private static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null || a.length() != b.length()) {
            return false;
        }
        int diff = 0;
        for (int i = 0; i < a.length(); i++) {
            diff |= a.charAt(i) ^ b.charAt(i);
        }
        return diff == 0;
    }
}
