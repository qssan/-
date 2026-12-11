package edu.sustech.xiangqi;

import java.awt.Point;
import java.util.ArrayList;

/*红方下黑方上， 棋盘用一个 char[10][9] 数组表示，每个格子放一个字符， null表示这个格子是空的
 大写字母是红：K 帅、A 仕、B 相、N 马、R 车、C 炮、P 兵
 小写字母是黑：k 将、a 士、b 象、n 马、r 车、c 炮、p 卒 */

public class Board {

    public static final int ROWS = 10;
    public static final int COLS = 9;

    // 棋盘
    public char[][] grid = new char[ROWS][COLS];

    // 现在是不是红方轮次
    public boolean redTurn = true;

    // 对局是否结束
    public boolean gameOver = false;

    // 对局结果："红方胜"、"黑方胜"、"和棋"，没结束就是空串
    public String result = "";

    //一些说明："将军"、"将死"、"困毙"、"红方认输" 等
    public String message = "";

    // 棋谱，每走一步就加一条。
    public ArrayList<Move> history = new ArrayList<Move>();

    public Board() {
        reset();
    }

    // 摆棋

    public void reset() {
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                grid[r][c] = 0;
            }
        }

        // 黑方在上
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
    // 小工具
    // 读一个格子当前是什么棋子；越界就当作空
    public char get(int row, int col) {
        if (row < 0 || row >= ROWS || col < 0 || col >= COLS) {
            return 0;
        }
        return grid[row][col];
    }
    //大写字母是红方
    public static boolean isRed(char p) {
        return p >= 'A' && p <= 'Z';
    }
    // 棋子中文名一一对应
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
    // 这个格子是不是在某一方的九宫格
    public static boolean inPalace(int row, int col, boolean red) {
        if (col < 3 || col > 5) {
            return false;
        }
        return red ? (row >= 7 && row <= 9) : (row >= 0 && row <= 2);
    }
    // 两个格子之间（不含两头）有几个棋。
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
    // 走法规则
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

            case 'a':   // 仕/士：九宫格走之字
                return Math.abs(dr) == 1 && Math.abs(dc) == 1 && inPalace(toRow, toCol, red);

            case 'b':   // 相/象：走田，堵象眼不能走
                if (Math.abs(dr) != 2 || Math.abs(dc) != 2) {
                    return false;
                }
                if (red ? toRow < 5 : toRow > 4) {
                    return false;
                }
                return grid[(fromRow + toRow) / 2][(fromCol + toCol) / 2] == 0;

            case 'n':   // 马：走日，马腿被拌不能走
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

            case 'r':   // 车
                if (fromRow != toRow && fromCol != toCol) {
                    return false;
                }
                return countBetween(fromRow, fromCol, toRow, toCol) == 0;

            case 'c':   // 炮
                if (fromRow != toRow && fromCol != toCol) {
                    return false;
                }
                int between = countBetween(fromRow, fromCol, toRow, toCol);
                if (target == 0) {
                    return between == 0;
                }
                return between == 1;

            case 'p':   // 兵/卒：过河前只能往前，过河以后可左右走，勇士永不后退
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

    // 找某一方的帅/将。返回的 Point 里 x 是列、y 是行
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

    // 王不见王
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

    // 某一方是不是正被将军
    public boolean inCheck(boolean red) {
        Point general = findGeneral(red);
        if (general == null) {
            return true;    // 好像并不会出现这种情况，这是一个滚木
        }
        if (generalsFaceToFace()) {
            return true;
        }
        // 看看对方的每个棋子会不会将军
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                char p = grid[r][c];
                if (p == 0 || isRed(p) == red) {
                    continue;   // 只看对方的棋子
                }
                if (Character.toLowerCase(p) == 'k') {
                    continue;   // 将帅的攻击只有王不见王，已判断
                }
                if (canMove(r, c, general.y, general.x)) {
                    return true;
                }
            }
        }
        return false;
    }

    //先看棋子自己的走法canMove，再检查走完是否被将军。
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

    //当前棋子所有合法的落点
    public ArrayList<Point> legalMoves(int fromRow, int fromCol) {
        ArrayList<Point> list = new ArrayList<Point>();
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                if (r == fromRow && c == fromCol) {
                    continue;
                }
                if (isLegalMove(fromRow, fromCol, r, c)) {
                    list.add(new Point(c, r));   // Point 的 x 是列，y 是行。。。。
                }
            }
        }
        return list;
    }

    //是否将死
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

    // 走棋、悔棋、结束
    //走试试，走不了再说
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

    //悔棋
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

    //认输
    public void resign(boolean red) {
        gameOver = true;
        result = red ? "黑方胜" : "红方胜";
        message = red ? "红方认输" : "黑方认输";
    }

    //和棋
    public void agreeDraw() {
        gameOver = true;
        result = "和棋";
        message = "双方同意和棋";
    }

    // 每走完一步看看有没有将军,是不是将死了
    private void updateStatus() {
        boolean side = redTurn;      // 现在轮到谁走
        if (!hasMove(side)) {
            // 一步都走不了：被将军是将死，没被将军是困毙
            gameOver = true;
            result = side ? "黑方胜" : "红方胜";
            message = inCheck(side) ? "将死" : "困毙";
        } else {
            message = inCheck(side) ? "将军" : "";
        }
    }

    //读存档的时候完整复制历史棋局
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

    //走棋记录红方的纵线从右往左数一到九，黑方从左往右数1-9
    public static String notation(char p, int fromRow, int fromCol, int toRow, int toCol) {
        boolean red = isRed(p);
        int fromFile = red ? 9 - fromCol : fromCol + 1;
        int toFile = red ? 9 - toCol : toCol + 1;

        String text = (red ? "红 " : "黑 ") + nameOf(p) + number(fromFile, red);

        if (fromRow == toRow) {
            // 同一行走过去是平
            return text + "平" + number(toFile, red);
        }

        boolean forward = red ? toRow < fromRow : toRow > fromRow;
        text = text + (forward ? "进" : "退");

        char type = Character.toLowerCase(p);
        if (type == 'n' || type == 'b' || type == 'a') {
            // 走斜线的"进几就是走到第几条纵线
            return text + number(toFile, red);
        }
        // 其它棋子说的是走几格
        return text + number(Math.abs(toRow - fromRow), red);
    }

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
