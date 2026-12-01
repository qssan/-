package edu.sustech.xiangqi.model;

/**
 * 中文记谱工具，例如“炮二平五”“马8进7”。
 * <p>红方纵线从右到左记为 1-9（中文数字），黑方从左到右记为 1-9（阿拉伯数字）。
 * 车、炮、兵、将的进退记步数，马、相、仕的进退记目标纵线。</p>
 */
public final class MoveNotation {
    private static final String[] CHINESE = {"一", "二", "三", "四", "五", "六", "七", "八", "九"};

    private MoveNotation() {
    }

    public static String describe(Piece piece, int fromRow, int fromCol, int toRow, int toCol) {
        boolean red = piece.isRed();
        String name = piece.getName();

        int fromFile = red ? 9 - fromCol : fromCol + 1;
        int toFile = red ? 9 - toCol : toCol + 1;

        StringBuilder sb = new StringBuilder(8);
        sb.append(red ? "红 " : "黑 ").append(name).append(number(fromFile, red));

        if (fromRow == toRow) {
            sb.append("平").append(number(toFile, red));
        } else {
            boolean forward = red ? toRow < fromRow : toRow > fromRow;
            sb.append(forward ? "进" : "退");
            PieceType type = piece.getType();
            if (type == PieceType.HORSE || type == PieceType.ELEPHANT || type == PieceType.ADVISOR) {
                sb.append(number(toFile, red));
            } else {
                sb.append(number(Math.abs(toRow - fromRow), red));
            }
        }
        return sb.toString();
    }

    private static String number(int value, boolean red) {
        if (value < 1 || value > 9) {
            return String.valueOf(value);
        }
        return red ? CHINESE[value - 1] : String.valueOf(value);
    }
}
