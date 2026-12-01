package edu.sustech.xiangqi.model;

/** 车：沿横线或竖线任意距离，路径上不能有棋子阻挡。 */
public class RookPiece extends Piece {
    public RookPiece() {
        this(true);
    }

    public RookPiece(boolean red) {
        super(PieceType.ROOK.displayName(red), red, PieceType.ROOK);
    }

    @Override
    public boolean canMove(Board board, int fromRow, int fromCol, int toRow, int toCol) {
        if (fromRow != toRow && fromCol != toCol) {
            return false;
        }
        return Board.countPiecesBetween(board, fromRow, fromCol, toRow, toCol) == 0;
    }
}
