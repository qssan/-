package edu.sustech.xiangqi.model;

/** 仕（士）：每次斜走一格，不能离开九宫。 */
public class AdvisorPiece extends Piece {
    public AdvisorPiece() {
        this(true);
    }

    public AdvisorPiece(boolean red) {
        super(PieceType.ADVISOR.displayName(red), red, PieceType.ADVISOR);
    }

    @Override
    public boolean canMove(Board board, int fromRow, int fromCol, int toRow, int toCol) {
        // 行和列必须都变化一格，不能直走、原地停留或跨越多格
        if (Math.abs(toRow - fromRow) != 1 || Math.abs(toCol - fromCol) != 1) {
            return false;
        }
        // 红仕只在第 7-9 行，黑士只在第 0-2 行的九宫内活动
        return GeneralPiece.inPalace(toRow, toCol, isRed());
    }
}
