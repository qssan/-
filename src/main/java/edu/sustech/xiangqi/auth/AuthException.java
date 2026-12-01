package edu.sustech.xiangqi.auth;

/** 登录 / 注册失败时抛出，消息可直接展示给用户。 */
public class AuthException extends Exception {
    private static final long serialVersionUID = 1L;

    public AuthException(String message) {
        super(message);
    }
}
