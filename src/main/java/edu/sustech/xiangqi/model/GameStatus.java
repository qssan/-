package edu.sustech.xiangqi.model;

/** 对局状态。 */
public enum GameStatus {
    IN_PROGRESS,
    RED_WIN,
    BLACK_WIN,
    DRAW;

    public boolean isOver() {
        return this != IN_PROGRESS;
    }

    public String text() {
        return switch (this) {
            case IN_PROGRESS -> "对局进行中";
            case RED_WIN -> "红方胜";
            case BLACK_WIN -> "黑方胜";
            case DRAW -> "和棋";
        };
    }
}
