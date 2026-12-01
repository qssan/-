package edu.sustech.xiangqi.model;

/**
 * 相（象）：斜走两格，不能过河，且“塞象眼”时不能走。
 */
public class ElephantPiece extends Piece {
    public ElephantPiece() {
        this(true);
    }

    public ElephantPiece(boolean red) {
        super(PieceType.ELEPHANT.displayName(red), red, PieceType.ELEPHANT);
    }

    @Override
    public boolean canMove(Board board, int fromRow, int fromCol, int toRow, int toCol) {
        if (Math.abs(toRow - fromRow) != 2 || Math.abs(toCol - fromCol) != 2) {
            return false;
        }
        // 相/象不能过河：红方在第 5-9 行，黑方在第 0-4 行
        if (isRed() ? toRow < 5 : toRow > 4) {
            return false;
        }
        // 象眼
        int eyeRow = (fromRow + toRow) / 2;
        int eyeCol = (fromCol + toCol) / 2;
        return board.getPieceAt(eyeRow, eyeCol) == null;
    }
}
