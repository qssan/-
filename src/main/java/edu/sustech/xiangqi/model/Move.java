package edu.sustech.xiangqi.model;

/**
 * 一步棋的完整记录。
 * <p>保存坐标、走棋方、被吃掉的棋子以及中文记谱，
 * 用于显示上一步、棋谱列表、悔棋和存档。</p>
 */
public final class Move {
    private final int fromRow;
    private final int fromCol;
    private final int toRow;
    private final int toCol;
    private final boolean red;
    private final Piece captured;
    private final String notation;

    public Move(int fromRow, int fromCol, int toRow, int toCol,
                boolean red, Piece captured, String notation) {
        this.fromRow = fromRow;
        this.fromCol = fromCol;
        this.toRow = toRow;
        this.toCol = toCol;
        this.red = red;
        this.captured = captured;
        this.notation = notation;
    }

    public int getFromRow() {
        return fromRow;
    }

    public int getFromCol() {
        return fromCol;
    }

    public int getToRow() {
        return toRow;
    }

    public int getToCol() {
        return toCol;
    }

    public boolean isRed() {
        return red;
    }

    /** 被吃掉的棋子；没有吃子时为 {@code null}。 */
    public Piece getCaptured() {
        return captured;
    }

    /** 被吃棋子的存档字符；没有吃子时为 {@code '-'}。 */
    public char getCapturedFen() {
        return captured == null ? '-' : captured.getFenChar();
    }

    public String getNotation() {
        return notation;
    }

    public boolean isCapture() {
        return captured != null;
    }

    @Override
    public String toString() {
        return notation;
    }
}
