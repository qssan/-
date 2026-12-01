package edu.sustech.xiangqi;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;

/**
 * 棋盘面板：负责把棋盘画出来，也负责处理鼠标点击。
 *
 * <p>画的东西从上到下是：木板背景、横线竖线、九宫斜线、楚河汉界、
 * 上一步的标记、合法落点的绿点、棋子、选中的金圈、将军的红圈。</p>
 */
public class BoardPanel extends JPanel {

    /** 相邻两条线的距离（像素）。 */
    static final int CELL = 54;
    /** 第一条竖线、第一条横线的位置。 */
    static final int X0 = 58;
    static final int Y0 = 58;
    /** 棋盘本身的宽和高。 */
    static final int BOARD_W = CELL * (Board.COLS - 1);
    static final int BOARD_H = CELL * (Board.ROWS - 1);
    /** 整个面板的宽和高。 */
    public static final int WIDTH = X0 * 2 + BOARD_W;
    public static final int HEIGHT = Y0 * 2 + BOARD_H;

    static final Color BOARD_COLOR = new Color(0xE8CFA0);
    static final Color LINE_COLOR = new Color(0x7A5433);
    static final Color GOLD = new Color(0xD9AE64);
    static final Color GREEN = new Color(0x2F8F76);
    static final Color PIECE_FACE = new Color(0xF7EAD0);

    private final Board board;
    private final GameFrame frame;

    /** 当前选中的格子，-1 表示没选中。 */
    private int selectedRow = -1;
    private int selectedCol = -1;
    /** 选中棋子的所有合法落点。 */
    private ArrayList<Point> targets = new ArrayList<Point>();

    public BoardPanel(Board board, GameFrame frame) {
        this.board = board;
        this.frame = frame;
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                handleClick(e);
            }
        });
    }

    // ------------------------------------------------------------------
    // 鼠标
    // ------------------------------------------------------------------

    private void handleClick(MouseEvent e) {
        if (e.getButton() == MouseEvent.BUTTON3) {
            clearSelection();   // 右键取消选中
            return;
        }

        // 把屏幕坐标换算成棋盘的行和列
        int col = (int) Math.round((e.getX() - X0) / (double) CELL);
        int row = (int) Math.round((e.getY() - Y0) / (double) CELL);
        if (row < 0 || row >= Board.ROWS || col < 0 || col >= Board.COLS) {
            return;
        }
        // 离交叉点太远就算没点中
        int dx = e.getX() - px(col);
        int dy = e.getY() - py(row);
        if (dx * dx + dy * dy > 26 * 26) {
            return;
        }

        if (board.gameOver) {
            frame.setHint("这局已经结束了，点“新游戏”再来一局。");
            return;
        }

        char p = board.grid[row][col];

        if (selectedRow < 0) {
            // 还没选中棋子，现在点的这个是不是自己能走的棋子？
            if (p == 0) {
                return;
            }
            if (Board.isRed(p) != board.redTurn) {
                frame.setHint("现在轮到" + (board.redTurn ? "红方" : "黑方") + "走棋。");
                return;
            }
            select(row, col);
            return;
        }

        if (row == selectedRow && col == selectedCol) {
            clearSelection();   // 同一个棋子再点一下就取消
            return;
        }

        char selected = board.grid[selectedRow][selectedCol];
        if (p != 0 && Board.isRed(p) == Board.isRed(selected)) {
            select(row, col);   // 点自己的另一个棋子就是换一个选中
            return;
        }

        if (board.tryMove(selectedRow, selectedCol, row, col)) {
            clearSelection();
            frame.afterMove();
        } else {
            frame.setHint("这个棋子不能这么走。");
        }
    }

    private void select(int row, int col) {
        selectedRow = row;
        selectedCol = col;
        targets = board.legalMoves(row, col);
        frame.setHint("绿点是能走的位置，右键可以取消。");
        repaint();
    }

    /** 取消选中，把绿点和金圈都清掉。 */
    public void clearSelection() {
        selectedRow = -1;
        selectedCol = -1;
        targets = new ArrayList<Point>();
        repaint();
    }

    // ------------------------------------------------------------------
    // 画面
    // ------------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // 深色背景
        g.setColor(new Color(0x241C16));
        g.fillRect(0, 0, getWidth(), getHeight());

        // 木板
        g.setColor(new Color(0x3A2A1E));
        g.fillRoundRect(X0 - 36, Y0 - 36, BOARD_W + 72, BOARD_H + 72, 18, 18);
        g.setColor(BOARD_COLOR);
        g.fillRoundRect(X0 - 30, Y0 - 30, BOARD_W + 60, BOARD_H + 60, 12, 12);
        g.setColor(new Color(0x8A5B32));
        g.drawRoundRect(X0 - 30, Y0 - 30, BOARD_W + 60, BOARD_H + 60, 12, 12);

        drawLines(g);
        drawLastMove(g);
        drawTargets(g);
        drawPieces(g);
        drawSelection(g);
        drawCheck(g);
    }

    private void drawLines(Graphics2D g) {
        g.setColor(LINE_COLOR);

        // 十条横线
        for (int r = 0; r < Board.ROWS; r++) {
            g.drawLine(px(0), py(r), px(Board.COLS - 1), py(r));
        }

        // 九条竖线：最左最右两条是通的，中间七条在河界断开
        for (int c = 0; c < Board.COLS; c++) {
            if (c == 0 || c == Board.COLS - 1) {
                g.drawLine(px(c), py(0), px(c), py(Board.ROWS - 1));
            } else {
                g.drawLine(px(c), py(0), px(c), py(4));
                g.drawLine(px(c), py(5), px(c), py(Board.ROWS - 1));
            }
        }

        // 九宫的两条斜线
        g.drawLine(px(3), py(0), px(5), py(2));
        g.drawLine(px(5), py(0), px(3), py(2));
        g.drawLine(px(3), py(7), px(5), py(9));
        g.drawLine(px(5), py(7), px(3), py(9));

        // 楚河汉界
        g.setColor(new Color(0x8A5B32));
        g.setFont(new Font("Serif", Font.BOLD, 24));
        int riverY = (py(4) + py(5)) / 2;
        drawCenterText(g, "楚 河", px(2), riverY);
        drawCenterText(g, "汉 界", px(6), riverY);
    }

    private void drawLastMove(Graphics2D g) {
        if (board.history.isEmpty()) {
            return;
        }
        Move last = board.history.get(board.history.size() - 1);

        // 落点画一个淡黄色的光晕
        g.setColor(new Color(217, 174, 100, 80));
        g.fillOval(px(last.toCol) - 26, py(last.toRow) - 26, 52, 52);

        // 起点画一个小方框
        g.setColor(GOLD);
        g.setStroke(new BasicStroke(1.6f));
        g.drawRect(px(last.fromCol) - 9, py(last.fromRow) - 9, 18, 18);
        g.setStroke(new BasicStroke(1f));
    }

    private void drawTargets(Graphics2D g) {
        for (int i = 0; i < targets.size(); i++) {
            Point p = targets.get(i);
            int x = px(p.x);
            int y = py(p.y);
            if (board.grid[p.y][p.x] == 0) {
                // 空位置：画一个小绿点
                g.setColor(GREEN);
                g.fillOval(x - 7, y - 7, 14, 14);
            } else {
                // 可以吃子：画一个绿圈
                g.setColor(GREEN);
                g.setStroke(new BasicStroke(2.5f));
                g.drawOval(x - 25, y - 25, 50, 50);
                g.setStroke(new BasicStroke(1f));
            }
        }
    }

    private void drawPieces(Graphics2D g) {
        for (int r = 0; r < Board.ROWS; r++) {
            for (int c = 0; c < Board.COLS; c++) {
                char p = board.grid[r][c];
                if (p != 0) {
                    drawPiece(g, p, r, c);
                }
            }
        }
    }

    private void drawPiece(Graphics2D g, char p, int row, int col) {
        int x = px(col);
        int y = py(row);
        int r = 23;

        // 影子
        g.setColor(new Color(0, 0, 0, 55));
        g.fillOval(x - r + 1, y - r + 3, r * 2, r * 2);

        // 棋子面
        g.setColor(PIECE_FACE);
        g.fillOval(x - r, y - r, r * 2, r * 2);
        g.setColor(new Color(0x8A5B32));
        g.drawOval(x - r, y - r, r * 2, r * 2);

        // 里面一圈细线
        g.setColor(new Color(0xB08A5C));
        g.drawOval(x - r + 4, y - r + 4, (r - 4) * 2, (r - 4) * 2);

        // 棋子上的字
        g.setFont(new Font("Serif", Font.BOLD, 27));
        g.setColor(Board.isRed(p) ? new Color(0xB3281F) : new Color(0x241F1B));
        drawCenterText(g, Board.nameOf(p), x, y);
    }

    private void drawSelection(Graphics2D g) {
        if (selectedRow < 0) {
            return;
        }
        int x = px(selectedCol);
        int y = py(selectedRow);

        g.setColor(new Color(217, 174, 100, 70));
        g.fillOval(x - 29, y - 29, 58, 58);
        g.setColor(GOLD);
        g.setStroke(new BasicStroke(2.6f));
        g.drawOval(x - 28, y - 28, 56, 56);
        g.setStroke(new BasicStroke(1f));
    }

    private void drawCheck(Graphics2D g) {
        if (board.gameOver) {
            return;
        }
        if (!board.inCheck(board.redTurn)) {
            return;
        }
        Point general = board.findGeneral(board.redTurn);
        if (general == null) {
            return;
        }
        g.setColor(new Color(0xD2402F));
        g.setStroke(new BasicStroke(3f));
        g.drawOval(px(general.x) - 25, py(general.y) - 25, 50, 50);
        g.setStroke(new BasicStroke(1f));
    }

    /** 把文字画在 (x, y) 的正中间。 */
    private void drawCenterText(Graphics2D g, String text, int x, int y) {
        FontMetrics fm = g.getFontMetrics();
        int textX = x - fm.stringWidth(text) / 2;
        int textY = y + (fm.getAscent() - fm.getDescent()) / 2;
        g.drawString(text, textX, textY);
    }

    /** 第 col 条竖线的 x 坐标。 */
    private int px(int col) {
        return X0 + col * CELL;
    }

    /** 第 row 条横线的 y 坐标。 */
    private int py(int row) {
        return Y0 + row * CELL;
    }
}
