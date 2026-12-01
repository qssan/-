package edu.sustech.xiangqi;

import java.awt.Point;
import java.util.ArrayList;

/**
 * 棋盘和全部下棋规则。
 *
 * <p>棋盘用一个 char[10][9] 数组表示，每个格子放一个字符：</p>
 * <ul>
 *   <li>{@code 0} 表示这个格子是空的</li>
 *   <li>大写字母是红方：K 帅、A 仕、B 相、N 马、R 车、C 炮、P 兵</li>
 *   <li>小写字母是黑方：k 将、a 士、b 象、n 马、r 车、c 炮、p 卒</li>
 * </ul>
 *
 * <p>第 0 行在最上面（黑方那边），第 9 行在最下面（红方那边）。</p>
 */
public class Board {

    public static final int ROWS = 10;
    public static final int COLS = 9;

    /** 棋盘。grid[行][列] */
    public char[][] grid = new char[ROWS][COLS];

    /** 现在是不是轮到红方走。 */
    public boolean redTurn = true;

    /** 对局是不是已经结束了。 */
    public boolean gameOver = false;

    /** 对局结果："红方胜"、"黑方胜"、"和棋"，没结束就是空串。 */
    public String result = "";

    /** 附加说明："将军"、"将死"、"困毙"、"红方认输" 等等。 */
    public String message = "";

    /** 棋谱，每走一步就加一条。 */
    public ArrayList<Move> history = new ArrayList<Move>();

    public Board() {
        reset();
    }

    // ------------------------------------------------------------------
    // 摆棋
    // ------------------------------------------------------------------

    /** 把棋子摆回开局的位置。 */
    public void reset() {
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                grid[r][c] = 0;
            }
        }

        // 黑方在上边
        String blackBack = "rnbakabnr";
        for (int c = 0; c < COLS; c++) {
            grid[0][c] = blackBack.charAt(c);
        }
        grid[2][1] = 'c';
        grid[2][7] = 'c';
        for (int c = 0; c < COLS; c += 2) {
            grid[3][c] = 'p';
        }

        // 红方在下边
        for (int c = 0; c < COLS; c += 2) {
            grid[6][c] = 'P';
        }
        grid[7][1] = 'C';
        grid[7][7] = 'C';
        String redBack = "RNBAKABNR";
        for (int c = 0; c < COLS; c++) {
            grid[9][c] = redBack.charAt(c);
        }

        redTurn = true;
        gameOver = false;
        result = "";
        message = "";
        history.clear();
    }

    // ------------------------------------------------------------------
    // 小工具
    // ------------------------------------------------------------------

    /** 读一个格子；越界就当作空。 */
    public char get(int row, int col) {
        if (row < 0 || row >= ROWS || col < 0 || col >= COLS) {
            return 0;
        }
        return grid[row][col];
    }

    /** 大写字母是红方。 */
    public static boolean isRed(char p) {
        return p >= 'A' && p <= 'Z';
    }

    /** 棋子的中文名。 */
    public static String nameOf(char p) {
        switch (Character.toLowerCase(p)) {
            case 'k':
                return isRed(p) ? "帅" : "将";
            case 'a':
                return isRed(p) ? "仕" : "士";
            case 'b':
                return isRed(p) ? "相" : "象";
            case 'n':
                return "马";
            case 'r':
                return "车";
            case 'c':
                return "炮";
            case 'p':
                return isRed(p) ? "兵" : "卒";
            default:
                return "";
        }
    }

    /** 这个格子是不是在某一方的九宫里。 */
    public static boolean inPalace(int row, int col, boolean red) {
        if (col < 3 || col > 5) {
            return false;
        }
        return red ? (row >= 7 && row <= 9) : (row >= 0 && row <= 2);
    }

    /** 两个格子之间（不含两头）有几个棋子。不在同一行也不在同一列时返回 -1。 */
    public int countBetween(int fromRow, int fromCol, int toRow, int toCol) {
        int count = 0;
        if (fromRow == toRow) {
            int step = toCol > fromCol ? 1 : -1;
            for (int c = fromCol + step; c != toCol; c += step) {
                if (grid[fromRow][c] != 0) {
                    count++;
                }
            }
            return count;
        }
        if (fromCol == toCol) {
            int step = toRow > fromRow ? 1 : -1;
            for (int r = fromRow + step; r != toRow; r += step) {
                if (grid[r][fromCol] != 0) {
                    count++;
                }
            }
            return count;
        }
        return -1;
    }

    // ------------------------------------------------------------------
    // 走法规则
    // ------------------------------------------------------------------

    /**
     * 这枚棋子能不能这样走。
     * 这里只看棋子自己的走法（车走直线、马走日字……），
     * 还不管"走完会不会被将军"，那一部分在 isLegalMove 里检查。
     */
    public boolean canMove(int fromRow, int fromCol, int toRow, int toCol) {
        char p = get(fromRow, fromCol);
        char target = get(toRow, toCol);
        if (p == 0) {
            return false;
        }
        // 不能吃自己的棋子
        if (target != 0 && isRed(target) == isRed(p)) {
            return false;
        }

        int dr = toRow - fromRow;
        int dc = toCol - fromCol;
        boolean red = isRed(p);

        switch (Character.toLowerCase(p)) {
            case 'k':   // 帅/将：九宫里横竖走一步
                return Math.abs(dr) + Math.abs(dc) == 1 && inPalace(toRow, toCol, red);

            case 'a':   // 仕/士：九宫里斜走一步
                return Math.abs(dr) == 1 && Math.abs(dc) == 1 && inPalace(toRow, toCol, red);

            case 'b':   // 相/象：斜走两格，不能过河，象眼被堵住不能走
                if (Math.abs(dr) != 2 || Math.abs(dc) != 2) {
                    return false;
                }
                if (red ? toRow < 5 : toRow > 4) {
                    return false;
                }
                return grid[(fromRow + toRow) / 2][(fromCol + toCol) / 2] == 0;

            case 'n':   // 马：走"日"字，马腿被堵住不能走
                if (!((Math.abs(dr) == 2 && Math.abs(dc) == 1)
                        || (Math.abs(dr) == 1 && Math.abs(dc) == 2))) {
                    return false;
                }
                int legRow = fromRow;
                int legCol = fromCol;
                if (Math.abs(dr) == 2) {
                    legRow = fromRow + dr / 2;
                } else {
                    legCol = fromCol + dc / 2;
                }
                return grid[legRow][legCol] == 0;

            case 'r':   // 车：横竖随便走多远，中间不能有棋子
                if (fromRow != toRow && fromCol != toCol) {
                    return false;
                }
                return countBetween(fromRow, fromCol, toRow, toCol) == 0;

            case 'c':   // 炮：走起来和车一样；吃子的时候必须刚好隔一个棋子
                if (fromRow != toRow && fromCol != toCol) {
                    return false;
                }
                int between = countBetween(fromRow, fromCol, toRow, toCol);
                if (target == 0) {
                    return between == 0;
                }
                return between == 1;

            case 'p':   // 兵/卒：向前一步；过河以后还可以左右走一步，永远不能后退
                int forward = red ? -1 : 1;
                if (dc == 0 && dr == forward) {
                    return true;
                }
                boolean crossedRiver = red ? fromRow <= 4 : fromRow >= 5;
                return crossedRiver && dr == 0 && Math.abs(dc) == 1;

            default:
                return false;
        }
    }

    /** 找某一方的帅/将。返回的 Point 里 x 是列、y 是行；找不到返回 null。 */
    public Point findGeneral(boolean red) {
        char general = red ? 'K' : 'k';
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                if (grid[r][c] == general) {
                    return new Point(c, r);
                }
            }
        }
        return null;
    }

    /** 两个帅/将是不是在同一列上直接照面（中间没有棋子）。 */
    public boolean generalsFaceToFace() {
        Point redGeneral = findGeneral(true);
        Point blackGeneral = findGeneral(false);
        if (redGeneral == null || blackGeneral == null) {
            return false;
        }
        if (redGeneral.x != blackGeneral.x) {
            return false;
        }
        for (int r = blackGeneral.y + 1; r < redGeneral.y; r++) {
            if (grid[r][redGeneral.x] != 0) {
                return false;
            }
        }
        return true;
    }

    /** 某一方是不是正被将军。 */
    public boolean inCheck(boolean red) {
        Point general = findGeneral(red);
        if (general == null) {
            return true;    // 帅都被吃了，当然算"被将军"
        }
        if (generalsFaceToFace()) {
            return true;
        }
        // 看看对方的每个棋子能不能吃到帅/将
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                char p = grid[r][c];
                if (p == 0 || isRed(p) == red) {
                    continue;   // 只看对方的棋子
                }
                if (Character.toLowerCase(p) == 'k') {
                    continue;   // 帅的攻击只有"照面"，上面已经判断过了
                }
                if (canMove(r, c, general.y, general.x)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 这一步棋合不合法。
     * 先看棋子自己的走法，再检查"走完以后自己会不会被将军"。
     * 检查的办法很土但很好用：先假装走一步，看看会不会被将军，再把棋子放回去。
     */
    public boolean isLegalMove(int fromRow, int fromCol, int toRow, int toCol) {
        if (fromRow < 0 || fromRow >= ROWS || fromCol < 0 || fromCol >= COLS) {
            return false;
        }
        if (toRow < 0 || toRow >= ROWS || toCol < 0 || toCol >= COLS) {
            return false;
        }
        char p = grid[fromRow][fromCol];
        if (p == 0) {
            return false;
        }
        if (!canMove(fromRow, fromCol, toRow, toCol)) {
            return false;
        }

        char target = grid[toRow][toCol];
        grid[toRow][toCol] = p;         // 假装走一步
        grid[fromRow][fromCol] = 0;
        boolean safe = !inCheck(isRed(p));   // 走完会不会被将军
        grid[fromRow][fromCol] = p;     // 放回去
        grid[toRow][toCol] = target;
        return safe;
    }

    /** 这枚棋子所有能走的落点。 */
    public ArrayList<Point> legalMoves(int fromRow, int fromCol) {
        ArrayList<Point> list = new ArrayList<Point>();
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                if (r == fromRow && c == fromCol) {
                    continue;
                }
                if (isLegalMove(fromRow, fromCol, r, c)) {
                    list.add(new Point(c, r));   // Point 的 x 是列，y 是行
                }
            }
        }
        return list;
    }

    /** 某一方还有没有棋可以走。 */
    public boolean hasMove(boolean red) {
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                char p = grid[r][c];
                if (p == 0 || isRed(p) != red) {
                    continue;
                }
                if (!legalMoves(r, c).isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }

    // ------------------------------------------------------------------
    // 走棋、悔棋、结束
    // ------------------------------------------------------------------

    /** 走一步棋。走不了就返回 false。 */
    public boolean tryMove(int fromRow, int fromCol, int toRow, int toCol) {
        if (gameOver) {
            return false;
        }
        char p = grid[fromRow][fromCol];
        if (p == 0 || isRed(p) != redTurn) {
            return false;
        }
        if (!isLegalMove(fromRow, fromCol, toRow, toCol)) {
            return false;
        }

        char captured = grid[toRow][toCol];
        String text = notation(p, fromRow, fromCol, toRow, toCol);

        grid[toRow][toCol] = p;
        grid[fromRow][fromCol] = 0;
        history.add(new Move(fromRow, fromCol, toRow, toCol, p, captured, text));
        redTurn = !redTurn;     // 换对方走
        updateStatus();
        return true;
    }

    /** 悔棋：把最后一步撤掉。没有棋可以悔就返回 false。 */
    public boolean undo() {
        if (history.isEmpty()) {
            return false;
        }
        Move last = history.remove(history.size() - 1);
        grid[last.fromRow][last.fromCol] = last.piece;
        grid[last.toRow][last.toCol] = last.captured;
        redTurn = isRed(last.piece);   // 还是原来那一方走
        gameOver = false;
        result = "";
        message = "";
        return true;
    }

    /** 认输。red 表示认输的是红方。 */
    public void resign(boolean red) {
        gameOver = true;
        result = red ? "黑方胜" : "红方胜";
        message = red ? "红方认输" : "黑方认输";
    }

    /** 双方同意和棋。 */
    public void agreeDraw() {
        gameOver = true;
        result = "和棋";
        message = "双方同意和棋";
    }

    /** 每走完一步都调用：看看有没有将军，是不是已经分出胜负。 */
    private void updateStatus() {
        boolean side = redTurn;      // 现在轮到谁走
        if (!hasMove(side)) {
            // 一步都走不了：被将军是将死，没被将军是困毙，两种都算输
            gameOver = true;
            result = side ? "黑方胜" : "红方胜";
            message = inCheck(side) ? "将死" : "困毙";
        } else {
            message = inCheck(side) ? "将军" : "";
        }
    }

    /** 把另一局棋的局面复制过来（读存档的时候用）。 */
    public void copyFrom(Board other) {
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                grid[r][c] = other.grid[r][c];
            }
        }
        redTurn = other.redTurn;
        gameOver = other.gameOver;
        result = other.result;
        message = other.message;
        history.clear();
        history.addAll(other.history);
    }

    // ------------------------------------------------------------------
    // 中文记谱
    // ------------------------------------------------------------------

    /**
     * 生成中文记谱，比如 "红 炮二平五"、"黑 马2进3"。
     * 红方的纵线从右往左数 1-9（用中文数字），黑方从左往右数 1-9（用阿拉伯数字）。
     */
    public static String notation(char p, int fromRow, int fromCol, int toRow, int toCol) {
        boolean red = isRed(p);
        int fromFile = red ? 9 - fromCol : fromCol + 1;
        int toFile = red ? 9 - toCol : toCol + 1;

        String text = (red ? "红 " : "黑 ") + nameOf(p) + number(fromFile, red);

        if (fromRow == toRow) {
            // 同一行走过去就是"平"
            return text + "平" + number(toFile, red);
        }

        boolean forward = red ? toRow < fromRow : toRow > fromRow;
        text = text + (forward ? "进" : "退");

        char type = Character.toLowerCase(p);
        if (type == 'n' || type == 'b' || type == 'a') {
            // 马、相、仕走斜线，"进三"说的是走到第几条纵线
            return text + number(toFile, red);
        }
        // 其它棋子说的是"走几格"
        return text + number(Math.abs(toRow - fromRow), red);
    }

    /** 1-9 的数字：红方用中文，黑方用阿拉伯数字。 */
    private static String number(int n, boolean red) {
        if (!red) {
            return String.valueOf(n);
        }
        String[] chinese = {"一", "二", "三", "四", "五", "六", "七", "八", "九"};
        if (n < 1 || n > 9) {
            return String.valueOf(n);
        }
        return chinese[n - 1];
    }
}
