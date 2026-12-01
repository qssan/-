package edu.sustech.xiangqi.model;

/**
 * 将（帅）：每次沿横线或竖线走一格，不能走出九宫。
 * <p>“双方将帅不得照面”的规则在 {@link Board} 中统一处理。</p>
 */
public class GeneralPiece extends Piece {
    public GeneralPiece() {
        this(true);
    }

    public GeneralPiece(boolean red) {
        super(PieceType.GENERAL.displayName(red), red, PieceType.GENERAL);
    }

    @Override
    public boolean canMove(Board board, int fromRow, int fromCol, int toRow, int toCol) {
        int dRow = Math.abs(toRow - fromRow);
        int dCol = Math.abs(toCol - fromCol);
        if (dRow + dCol != 1) {
            return false;
        }
        return inPalace(toRow, toCol, isRed());
    }

    /** 判断某个交叉点是否位于该方的九宫之内。 */
    public static boolean inPalace(int row, int col, boolean red) {
        if (col < 3 || col > 5) {
            return false;
        }
        return red ? row >= 7 && row <= 9 : row >= 0 && row <= 2;
    }
}
