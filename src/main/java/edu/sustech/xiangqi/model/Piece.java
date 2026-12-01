package edu.sustech.xiangqi.model;

/**
 * 棋子的抽象父类。
 * <p>棋子只保存“我是谁、我属于哪一方”，具体位置由 {@link Board} 的二维数组下标表示，
 * 因此棋子对象可以在棋盘上移动而无需修改自身字段。</p>
 */
public abstract class Piece {
    private final String name;
    private final boolean red;
    private final PieceType type;

    protected Piece(String name, boolean red, PieceType type) {
        this.name = name;
        this.red = red;
        this.type = type;
    }

    public String getName() {
        return name;
    }

    public boolean isRed() {
        return red;
    }

    public PieceType getType() {
        return type;
    }

    /** 存档编码：红方大写、黑方小写。 */
    public char getFenChar() {
        return red ? type.fen() : Character.toLowerCase(type.fen());
    }

    /** 复制一个同种同色的新棋子（读取存档时使用）。 */
    public Piece copy() {
        return PieceType.create(red, type);
    }

    /**
     * 判断本棋子的局部走法是否合法。
     * <p>这里只考虑棋子自身的几何规则与阻挡（包括炮的“炮架”），
     * 回合、己方占用、将军等全局规则由 {@link Board} 统一检查。</p>
     *
     * @return 是否可以移动
     */
    public abstract boolean canMove(Board board, int fromRow, int fromCol, int toRow, int toCol);
}
