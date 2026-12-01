package edu.sustech.xiangqi.persist;

/** 存档读写失败（文件损坏、被修改、格式不合法等），消息可直接展示给用户。 */
public class SaveException extends Exception {
    private static final long serialVersionUID = 1L;

    public SaveException(String message) {
        super(message);
    }

    public SaveException(String message, Throwable cause) {
        super(message, cause);
    }
}
