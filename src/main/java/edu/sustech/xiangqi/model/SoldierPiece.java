package edu.sustech.xiangqi.model;

/**
 * 兵（卒）：只能向前走一格；过河后还可以左右走一格，但永远不能后退。
 * <p>红方向上（行号减小），黑方向下（行号增大）。</p>
 */
public class SoldierPiece extends Piece {
    public SoldierPiece() {
        this(true);
    }

    public SoldierPiece(boolean red) {
        super(PieceType.SOLDIER.displayName(red), red, PieceType.SOLDIER);
    }

    @Override
    public boolean canMove(Board board, int fromRow, int fromCol, int toRow, int toCol) {
        int dRow = toRow - fromRow;
        int dCol = toCol - fromCol;

        int forward = isRed() ? -1 : 1;
        if (dCol == 0 && dRow == forward) {
            return true;
        }

        // 过河后才能横走：红兵行号 <= 4，黑卒行号 >= 5
        boolean crossedRiver = isRed() ? fromRow <= 4 : fromRow >= 5;
        return crossedRiver && dRow == 0 && Math.abs(dCol) == 1;
    }
}
