package edu.sustech.xiangqi.model;

/**
 * 马：走“日”字，出发方向紧邻的交叉点有棋子时被“蹩马腿”。
 */
public class HorsePiece extends Piece {
    public HorsePiece() {
        this(true);
    }

    public HorsePiece(boolean red) {
        super(PieceType.HORSE.displayName(red), red, PieceType.HORSE);
    }

    @Override
    public boolean canMove(Board board, int fromRow, int fromCol, int toRow, int toCol) {
        int dRow = Math.abs(toRow - fromRow);
        int dCol = Math.abs(toCol - fromCol);
        if (!((dRow == 2 && dCol == 1) || (dRow == 1 && dCol == 2))) {
            return false;
        }

        // 马腿：两步方向上的相邻点
        int legRow = fromRow;
        int legCol = fromCol;
        if (dRow == 2) {
            legRow += (toRow - fromRow) / 2;
        } else {
            legCol += (toCol - fromCol) / 2;
        }
        return board.getPieceAt(legRow, legCol) == null;
    }
}
