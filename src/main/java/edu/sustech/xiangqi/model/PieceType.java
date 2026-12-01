package edu.sustech.xiangqi.model;

/**
 * 棋子种类。
 * <p>集中保存“棋子名称 / 存档编码 / 实例创建”这三件与具体走法无关的信息，
 * 使得存档、棋谱、UI 都不需要认识七个具体的棋子类。</p>
 */
public enum PieceType {
    GENERAL('K', "帅", "将"),
    ADVISOR('A', "仕", "士"),
    ELEPHANT('B', "相", "象"),
    HORSE('N', "马", "马"),
    ROOK('R', "车", "车"),
    CANNON('C', "炮", "炮"),
    SOLDIER('P', "兵", "卒");

    private final char fen;
    private final String redName;
    private final String blackName;

    PieceType(char fen, String redName, String blackName) {
        this.fen = fen;
        this.redName = redName;
        this.blackName = blackName;
    }

    /** 存档中使用的字母编码（与 xiangqi FEN 一致，红方大写、黑方小写）。 */
    public char fen() {
        return fen;
    }

    public String displayName(boolean red) {
        return red ? redName : blackName;
    }

    /** 解析存档中的字母，大小写不敏感；非法字母返回 {@code null}。 */
    public static PieceType fromFen(char letter) {
        char upper = Character.toUpperCase(letter);
        for (PieceType type : values()) {
            if (type.fen == upper) {
                return type;
            }
        }
        return null;
    }

    /** 按种类和颜色创建棋子实例。 */
    public static Piece create(boolean red, PieceType type) {
        return switch (type) {
            case GENERAL -> new GeneralPiece(red);
            case ADVISOR -> new AdvisorPiece(red);
            case ELEPHANT -> new ElephantPiece(red);
            case HORSE -> new HorsePiece(red);
            case ROOK -> new RookPiece(red);
            case CANNON -> new CannonPiece(red);
            case SOLDIER -> new SoldierPiece(red);
        };
    }
}
