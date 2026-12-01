package edu.sustech.xiangqi.model;

/**
 * 炮：沿横线或竖线移动。
 * <p>不吃子时与车相同，路径上不能有棋子；吃子时必须恰好隔着一个“炮架”。</p>
 */
public class CannonPiece extends Piece {
    public CannonPiece() {
        this(true);
    }

    public CannonPiece(boolean red) {
        super(PieceType.CANNON.displayName(red), red, PieceType.CANNON);
    }

    @Override
    public boolean canMove(Board board, int fromRow, int fromCol, int toRow, int toCol) {
        if (fromRow != toRow && fromCol != toCol) {
            return false;
        }
        int between = Board.countPiecesBetween(board, fromRow, fromCol, toRow, toCol);
        boolean targetOccupied = board.getPieceAt(toRow, toCol) != null;
        if (targetOccupied) {
            // 吃子：必须且只能隔一个棋子
            return between == 1;
        }
        // 移动：路径必须畅通
        return between == 0;
    }
}
