package edu.sustech.xiangqi.model;

/** 当前登录的玩家（注册用户或游客）。 */
public final class PlayerSession {
    private final String name;
    private final boolean guest;

    private PlayerSession(String name, boolean guest) {
        this.name = name;
        this.guest = guest;
    }

    public static PlayerSession user(String name) {
        return new PlayerSession(name, false);
    }

    public static PlayerSession guest() {
        return new PlayerSession("游客", true);
    }

    public String getName() {
        return name;
    }

    public boolean isGuest() {
        return guest;
    }

    public String getDisplayName() {
        return guest ? "游客" : name;
    }
}
