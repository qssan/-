package edu.sustech.xiangqi.model;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 棋盘模型：保存棋子布局、回合、历史记录与对局状态，并统一检查和执行移动。
 * <p>所有“全局”规则（回合、己方占用、将军、将帅照面、胜负）都集中在这里，
 * 棋子类只负责自己的局部走法。</p>
 */
public class Board {
    public static final int ROWS = 10;
    public static final int COLS = 9;

    /** 初始局面中每种棋子每方的数量。 */
    private static final int[] MAX_COUNT = {1, 2, 2, 2, 2, 2, 5};

    private final Piece[][] pieces = new Piece[ROWS][COLS];
    private final List<Move> history = new ArrayList<>();

    private boolean redToMove = true;
    private GameStatus status = GameStatus.IN_PROGRESS;
    private String statusMessage = "";

    public Board() {
        reset();
    }

    // ------------------------------------------------------------------
    // 初始化
    // ------------------------------------------------------------------

    /** 恢复初始局面，并清空历史记录（重新开始一局）。 */
    public void reset() {
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                pieces[row][col] = null;
            }
        }
        setupInitialPosition();
        history.clear();
        redToMove = true;
        status = GameStatus.IN_PROGRESS;
        statusMessage = "";
    }

    private void setupInitialPosition() {
        PieceType[] backRank = {
                PieceType.ROOK, PieceType.HORSE, PieceType.ELEPHANT, PieceType.ADVISOR,
                PieceType.GENERAL, PieceType.ADVISOR, PieceType.ELEPHANT, PieceType.HORSE,
                PieceType.ROOK
        };

        // 黑方：上方
        for (int col = 0; col < COLS; col++) {
            pieces[0][col] = PieceType.create(false, backRank[col]);
        }
        pieces[2][1] = PieceType.create(false, PieceType.CANNON);
        pieces[2][7] = PieceType.create(false, PieceType.CANNON);
        for (int col = 0; col < COLS; col += 2) {
            pieces[3][col] = PieceType.create(false, PieceType.SOLDIER);
        }

        // 红方：下方
        for (int col = 0; col < COLS; col += 2) {
            pieces[6][col] = PieceType.create(true, PieceType.SOLDIER);
        }
        pieces[7][1] = PieceType.create(true, PieceType.CANNON);
        pieces[7][7] = PieceType.create(true, PieceType.CANNON);
        for (int col = 0; col < COLS; col++) {
            pieces[9][col] = PieceType.create(true, backRank[col]);
        }
    }

    // ------------------------------------------------------------------
    // 基本查询
    // ------------------------------------------------------------------

    public boolean isInside(int row, int col) {
        return row >= 0 && row < ROWS && col >= 0 && col < COLS;
    }

    public Piece getPieceAt(int row, int col) {
        if (!isInside(row, col)) {
            return null;
        }
        return pieces[row][col];
    }

    public boolean isRedToMove() {
        return redToMove;
    }

    public GameStatus getStatus() {
        return status;
    }

    /** 附加状态说明：“将军”“将死”“困毙”“红方认输”“双方同意和棋”等，可能为空串。 */
    public String getStatusMessage() {
        return statusMessage;
    }

    public int getMoveCount() {
        return history.size();
    }

    public List<Move> getHistory() {
        return Collections.unmodifiableList(history);
    }

    /** 上一步棋；尚未落子时为 {@code null}。 */
    public Move getLastMove() {
        return history.isEmpty() ? null : history.get(history.size() - 1);
    }

    /** 找到某方将帅的位置，坐标以 {@code x=列, y=行} 表示；找不到返回 {@code null}。 */
    public Point findGeneral(boolean red) {
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                Piece piece = pieces[row][col];
                if (piece != null && piece.isRed() == red && piece.getType() == PieceType.GENERAL) {
                    return new Point(col, row);
                }
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // 走法检查
    // ------------------------------------------------------------------

    /** 统计两交叉点之间（不含端点）的棋子数量；两点不在同一直线时返回 -1。 */
    public static int countPiecesBetween(Board board, int fromRow, int fromCol, int toRow, int toCol) {
        int count = 0;
        if (fromRow == toRow) {
            int step = Integer.signum(toCol - fromCol);
            for (int col = fromCol + step; col != toCol; col += step) {
                if (board.getPieceAt(fromRow, col) != null) {
                    count++;
                }
            }
            return count;
        }
        if (fromCol == toCol) {
            int step = Integer.signum(toRow - fromRow);
            for (int row = fromRow + step; row != toRow; row += step) {
                if (board.getPieceAt(row, fromCol) != null) {
                    count++;
                }
            }
            return count;
        }
        return -1;
    }

    /** 双方将帅是否在同一列上直接照面（中间无棋子）。 */
    public boolean generalsFaceEachOther() {
        Point redGeneral = findGeneral(true);
        Point blackGeneral = findGeneral(false);
        if (redGeneral == null || blackGeneral == null || redGeneral.x != blackGeneral.x) {
            return false;
        }
        int col = redGeneral.x;
        int start = Math.min(redGeneral.y, blackGeneral.y) + 1;
        int end = Math.max(redGeneral.y, blackGeneral.y);
        for (int row = start; row < end; row++) {
            if (pieces[row][col] != null) {
                return false;
            }
        }
        return true;
    }

    /** 某方是否正被将军（包含将帅照面）。 */
    public boolean isInCheck(boolean red) {
        Point general = findGeneral(red);
        if (general == null) {
            return true;
        }
        if (generalsFaceEachOther()) {
            return true;
        }
        return isAttackedBy(general.y, general.x, !red);
    }

    private boolean isAttackedBy(int row, int col, boolean byRed) {
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                Piece piece = pieces[r][c];
                if (piece == null || piece.isRed() != byRed) {
                    continue;
                }
                // 将帅对将帅的攻击只有“照面”，已由 generalsFaceEachOther() 处理
                if (piece.getType() == PieceType.GENERAL) {
                    continue;
                }
                if (piece.canMove(this, r, c, row, col)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 判断一步棋是否合法：坐标、占用、棋子走法，并且走完后己方将帅安全。
     * <p>该方法只做检查，不会改变棋盘。</p>
     */
    public boolean isLegalMove(int fromRow, int fromCol, int toRow, int toCol) {
        if (!isInside(fromRow, fromCol) || !isInside(toRow, toCol)) {
            return false;
        }
        if (fromRow == toRow && fromCol == toCol) {
            return false;
        }

        Piece piece = pieces[fromRow][fromCol];
        if (piece == null) {
            return false;
        }

        Piece target = pieces[toRow][toCol];
        if (target != null && target.isRed() == piece.isRed()) {
            return false;
        }

        if (!piece.canMove(this, fromRow, fromCol, toRow, toCol)) {
            return false;
        }

        // 试走后检查己方将帅是否安全
        pieces[toRow][toCol] = piece;
        pieces[fromRow][fromCol] = null;
        boolean safe = !isInCheck(piece.isRed());
        pieces[fromRow][fromCol] = piece;
        pieces[toRow][toCol] = target;
        return safe;
    }

    /** 某枚棋子当前所有合法落点，坐标以 {@code x=列, y=行} 表示。 */
    public List<Point> legalTargets(int fromRow, int fromCol) {
        List<Point> targets = new ArrayList<>();
        Piece piece = getPieceAt(fromRow, fromCol);
        if (piece == null) {
            return targets;
        }
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                if (isLegalMove(fromRow, fromCol, row, col)) {
                    targets.add(new Point(col, row));
                }
            }
        }
        return targets;
    }

    /** 某方是否还有至少一步合法走法。 */
    public boolean hasLegalMove(boolean red) {
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                Piece piece = pieces[row][col];
                if (piece == null || piece.isRed() != red) {
                    continue;
                }
                if (!legalTargets(row, col).isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }

    // ------------------------------------------------------------------
    // 执行移动 / 悔棋 / 结束
    // ------------------------------------------------------------------

    /**
     * 尝试走一步棋。
     *
     * @return 是否成功执行
     */
    public boolean tryMove(int fromRow, int fromCol, int toRow, int toCol) {
        if (status.isOver()) {
            return false;
        }
        Piece piece = getPieceAt(fromRow, fromCol);
        if (piece == null || piece.isRed() != redToMove) {
            return false;
        }
        if (!isLegalMove(fromRow, fromCol, toRow, toCol)) {
            return false;
        }

        Piece captured = pieces[toRow][toCol];
        String notation = MoveNotation.describe(piece, fromRow, fromCol, toRow, toCol);

        pieces[toRow][toCol] = piece;
        pieces[fromRow][fromCol] = null;

        history.add(new Move(fromRow, fromCol, toRow, toCol, piece.isRed(), captured, notation));
        redToMove = !redToMove;
        refreshStatus();
        return true;
    }

    /** 悔棋：撤销上一步。 */
    public boolean undo() {
        if (history.isEmpty()) {
            return false;
        }
        Move last = history.remove(history.size() - 1);
        Piece mover = pieces[last.getToRow()][last.getToCol()];
        if (mover == null) {
            // 数据异常时的保护，避免棋盘错乱
            return false;
        }
        pieces[last.getFromRow()][last.getFromCol()] = mover;
        pieces[last.getToRow()][last.getToCol()] = last.getCaptured();
        redToMove = last.isRed();
        status = GameStatus.IN_PROGRESS;
        statusMessage = "";
        return true;
    }

    /** 认输。 */
    public void resign(boolean red) {
        if (status.isOver()) {
            return;
        }
        status = red ? GameStatus.BLACK_WIN : GameStatus.RED_WIN;
        statusMessage = red ? "红方认输" : "黑方认输";
    }

    /** 双方同意和棋。 */
    public void agreeDraw() {
        if (status.isOver()) {
            return;
        }
        status = GameStatus.DRAW;
        statusMessage = "双方同意和棋";
    }

    private void refreshStatus() {
        boolean side = redToMove;
        if (!hasLegalMove(side)) {
            boolean check = isInCheck(side);
            status = side ? GameStatus.BLACK_WIN : GameStatus.RED_WIN;
            statusMessage = check ? "将死" : "困毙";
        } else {
            statusMessage = isInCheck(side) ? "将军" : "";
        }
    }

    // ------------------------------------------------------------------
    // 存档支持
    // ------------------------------------------------------------------

    /** 复制当前棋子布局（棋子不可变，可安全共享引用）。 */
    public Piece[][] snapshot() {
        Piece[][] copy = new Piece[ROWS][COLS];
        for (int row = 0; row < ROWS; row++) {
            System.arraycopy(pieces[row], 0, copy[row], 0, COLS);
        }
        return copy;
    }

    /** 用存档数据覆盖当前棋盘。 */
    public void loadSnapshot(Piece[][] snapshot, boolean redToMove, GameStatus status,
                             String statusMessage, List<Move> history) {
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                pieces[row][col] = snapshot[row][col];
            }
        }
        this.history.clear();
        this.history.addAll(history);
        this.redToMove = redToMove;
        this.status = status;
        this.statusMessage = statusMessage == null ? "" : statusMessage;
    }

    /** 每种棋子每方允许的最大数量，读档时用于校验。 */
    public static int maxCountOf(PieceType type) {
        return MAX_COUNT[type.ordinal()];
    }
}
