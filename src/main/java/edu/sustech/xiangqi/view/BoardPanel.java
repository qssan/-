package edu.sustech.xiangqi.view;

import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.Move;
import edu.sustech.xiangqi.model.Piece;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * 绘制棋盘、棋子、上一步高亮、选中效果与合法落点提示。
 * <p>本类只负责“画”，所有规则判断都来自 {@link Board}。</p>
 */
public final class BoardPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private static final int CELL = 56;
    private static final int MARGIN = 46;
    private static final int PAD = 18;
    private static final int PIECE_RADIUS = 23;
    private static final int HIT_RADIUS = 25;

    private static final int BOARD_WIDTH = MARGIN * 2 + CELL * (Board.COLS - 1);
    private static final int BOARD_HEIGHT = MARGIN * 2 + CELL * (Board.ROWS - 1);

    public static final int PREFERRED_WIDTH = BOARD_WIDTH + PAD * 2;
    public static final int PREFERRED_HEIGHT = BOARD_HEIGHT + PAD * 2;

    private static final int[][] MARK_POINTS = {
            {2, 1}, {2, 7}, {7, 1}, {7, 7},
            {3, 0}, {3, 2}, {3, 4}, {3, 6}, {3, 8},
            {6, 0}, {6, 2}, {6, 4}, {6, 6}, {6, 8}
    };

    private final Board board;
    private final List<Point> legalTargets = new ArrayList<>();

    private int selectedRow = -1;
    private int selectedCol = -1;

    public BoardPanel(Board board) {
        this.board = board;
        setOpaque(false);
        setPreferredSize(new Dimension(PREFERRED_WIDTH, PREFERRED_HEIGHT));
        setMinimumSize(new Dimension(PREFERRED_WIDTH, PREFERRED_HEIGHT));
    }

    // ------------------------------------------------------------------
    // 交互支持
    // ------------------------------------------------------------------

    /** 把屏幕坐标换算成交叉点；点在棋盘外或离交叉点太远时返回 {@code null}。 */
    public Point getIntersectionAt(int x, int y) {
        int col = (int) Math.round((x - originX()) / (double) CELL);
        int row = (int) Math.round((y - originY()) / (double) CELL);
        if (!board.isInside(row, col)) {
            return null;
        }
        int dx = x - screenX(col);
        int dy = y - screenY(row);
        if (dx * dx + dy * dy > HIT_RADIUS * HIT_RADIUS) {
            return null;
        }
        return new Point(col, row);
    }

    /** 交叉点在面板中的像素坐标，供测试或动画使用。 */
    public Point screenPosition(int row, int col) {
        return new Point(screenX(col), screenY(row));
    }

    public void showSelection(int row, int col) {
        selectedRow = row;
        selectedCol = col;
        if (row < 0) {
            legalTargets.clear();
        }
        repaint();
    }

    /** 选中棋子时显示其全部合法落点（高级功能：合法落点高亮）。 */
    public void showLegalTargets(List<Point> targets) {
        legalTargets.clear();
        if (targets != null) {
            legalTargets.addAll(targets);
        }
        repaint();
    }

    public void clearSelection() {
        selectedRow = -1;
        selectedCol = -1;
        legalTargets.clear();
        repaint();
    }

    // ------------------------------------------------------------------
    // 绘制
    // ------------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        paintSurface(g);
        paintGrid(g);
        paintRiverText(g);
        paintMarks(g);
        paintLastMove(g);
        paintLegalTargets(g);
        paintPieces(g);
        paintSelection(g);
        paintCheck(g);

        g.dispose();
    }

    private void paintSurface(Graphics2D g) {
        // 阴影
        g.setColor(new Color(0, 0, 0, 90));
        g.fill(new RoundRectangle2D.Float(PAD + 2f, PAD + 4f, BOARD_WIDTH, BOARD_HEIGHT, 18, 18));

        // 木纹底色
        g.setPaint(new GradientPaint(PAD, PAD, Theme.BOARD_LIGHT,
                PAD, PAD + BOARD_HEIGHT, Theme.BOARD_DARK));
        g.fill(new RoundRectangle2D.Float(PAD, PAD, BOARD_WIDTH, BOARD_HEIGHT, 18, 18));

        // 细微木纹
        g.setColor(new Color(0x8A5B32));
        for (int i = 0; i < BOARD_HEIGHT; i += 9) {
            g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.05f));
            g.drawLine(PAD + 4, PAD + i, PAD + BOARD_WIDTH - 4, PAD + i);
        }
        g.setComposite(java.awt.AlphaComposite.SrcOver);

        g.setColor(Theme.BOARD_EDGE);
        g.setStroke(new BasicStroke(2f));
        g.draw(new RoundRectangle2D.Float(PAD, PAD, BOARD_WIDTH, BOARD_HEIGHT, 18, 18));
    }

    private void paintGrid(Graphics2D g) {
        g.setColor(Theme.BOARD_LINE);
        g.setStroke(new BasicStroke(1.4f));

        // 横线 10 条
        for (int row = 0; row < Board.ROWS; row++) {
            g.drawLine(screenX(0), screenY(row), screenX(Board.COLS - 1), screenY(row));
        }
        // 竖线：两侧贯通，中间七条在河界处断开
        for (int col = 0; col < Board.COLS; col++) {
            if (col == 0 || col == Board.COLS - 1) {
                g.drawLine(screenX(col), screenY(0), screenX(col), screenY(Board.ROWS - 1));
            } else {
                g.drawLine(screenX(col), screenY(0), screenX(col), screenY(4));
                g.drawLine(screenX(col), screenY(5), screenX(col), screenY(Board.ROWS - 1));
            }
        }

        // 九宫斜线
        g.drawLine(screenX(3), screenY(0), screenX(5), screenY(2));
        g.drawLine(screenX(5), screenY(0), screenX(3), screenY(2));
        g.drawLine(screenX(3), screenY(7), screenX(5), screenY(9));
        g.drawLine(screenX(5), screenY(7), screenX(3), screenY(9));

        // 棋盘内圈：与棋子保持距离，避免压住边线上的棋子
        g.setColor(new Color(0x9A7047));
        g.setStroke(new BasicStroke(1.2f));
        g.draw(new RoundRectangle2D.Float(PAD + 8, PAD + 8,
                BOARD_WIDTH - 16f, BOARD_HEIGHT - 16f, 12, 12));
    }

    private void paintRiverText(Graphics2D g) {
        g.setFont(Theme.titleFont(java.awt.Font.BOLD, 26));
        g.setColor(new Color(0x7A5433));
        int riverY = (screenY(4) + screenY(5)) / 2;
        drawCenteredText(g, "楚 河", screenX(2), riverY);
        drawCenteredText(g, "汉 界", screenX(6), riverY);
    }

    private void paintMarks(Graphics2D g) {
        g.setColor(new Color(0x7A5433));
        g.setStroke(new BasicStroke(1.3f));
        int gap = 7;
        int len = 9;
        for (int[] point : MARK_POINTS) {
            int row = point[0];
            int col = point[1];
            int x = screenX(col);
            int y = screenY(row);
            for (int dx = -1; dx <= 1; dx += 2) {
                for (int dy = -1; dy <= 1; dy += 2) {
                    if ((dx < 0 && col == 0) || (dx > 0 && col == Board.COLS - 1)) {
                        continue;
                    }
                    if ((dy < 0 && row == 0) || (dy > 0 && row == Board.ROWS - 1)) {
                        continue;
                    }
                    int cx = x + dx * gap;
                    int cy = y + dy * gap;
                    g.drawLine(cx, cy, cx + dx * len, cy);
                    g.drawLine(cx, cy, cx, cy + dy * len);
                }
            }
        }
    }

    /** 上一步棋：起点虚线圆环，终点金色光晕，便于看清对手刚走的那一步。 */
    private void paintLastMove(Graphics2D g) {
        Move last = board.getLastMove();
        if (last == null) {
            return;
        }

        int fx = screenX(last.getFromCol());
        int fy = screenY(last.getFromRow());
        g.setColor(new Color(0x8C6F3F));
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                1f, new float[]{5f, 5f}, 0f));
        g.draw(new Ellipse2D.Float(fx - PIECE_RADIUS - 3, fy - PIECE_RADIUS - 3,
                (PIECE_RADIUS + 3) * 2f, (PIECE_RADIUS + 3) * 2f));

        int tx = screenX(last.getToCol());
        int ty = screenY(last.getToRow());
        g.setPaint(new RadialGradientPaint(new Point(tx, ty), PIECE_RADIUS + 12,
                new float[]{0.55f, 1f},
                new Color[]{Theme.withAlpha(0xD9AE64, 110), Theme.withAlpha(0xD9AE64, 0)}));
        g.fill(new Ellipse2D.Float(tx - PIECE_RADIUS - 12, ty - PIECE_RADIUS - 12,
                (PIECE_RADIUS + 12) * 2f, (PIECE_RADIUS + 12) * 2f));
    }

    private void paintLegalTargets(Graphics2D g) {
        for (Point target : legalTargets) {
            int x = screenX(target.x);
            int y = screenY(target.y);
            Piece occupant = board.getPieceAt(target.y, target.x);
            if (occupant == null) {
                g.setColor(Theme.withAlpha(0x2F8F76, 220));
                g.fill(new Ellipse2D.Float(x - 7, y - 7, 14, 14));
                g.setColor(Theme.withAlpha(0xFFFFFF, 150));
                g.fill(new Ellipse2D.Float(x - 2.5f, y - 2.5f, 5, 5));
            } else {
                g.setColor(Theme.withAlpha(0x2F8F76, 235));
                g.setStroke(new BasicStroke(2.6f));
                g.draw(new Ellipse2D.Float(x - PIECE_RADIUS - 3, y - PIECE_RADIUS - 3,
                        (PIECE_RADIUS + 3) * 2f, (PIECE_RADIUS + 3) * 2f));
            }
        }
    }

    private void paintPieces(Graphics2D g) {
        for (int row = 0; row < Board.ROWS; row++) {
            for (int col = 0; col < Board.COLS; col++) {
                Piece piece = board.getPieceAt(row, col);
                if (piece == null) {
                    continue;
                }
                paintPiece(g, piece, screenX(col), screenY(row));
            }
        }
    }

    private void paintPiece(Graphics2D g, Piece piece, int x, int y) {
        int r = PIECE_RADIUS;

        g.setColor(new Color(0, 0, 0, 55));
        g.fill(new Ellipse2D.Float(x - r + 1, y - r + 3, r * 2f, r * 2f));

        g.setPaint(new GradientPaint(x, y - r, Theme.PIECE_FACE_LIGHT, x, y + r, Theme.PIECE_FACE_DARK));
        g.fill(new Ellipse2D.Float(x - r, y - r, r * 2f, r * 2f));

        g.setColor(Theme.PIECE_RING);
        g.setStroke(new BasicStroke(2f));
        g.draw(new Ellipse2D.Float(x - r, y - r, r * 2f, r * 2f));

        g.setColor(new Color(0xB08A5C));
        g.setStroke(new BasicStroke(1f));
        g.draw(new Ellipse2D.Float(x - r + 4, y - r + 4, (r - 4) * 2f, (r - 4) * 2f));

        g.setColor(piece.isRed() ? Theme.PIECE_RED : Theme.PIECE_BLACK);
        g.setFont(Theme.pieceFont(28));
        drawCenteredText(g, piece.getName(), x, y);
    }

    private void paintSelection(Graphics2D g) {
        if (selectedRow < 0 || selectedCol < 0) {
            return;
        }
        int x = screenX(selectedCol);
        int y = screenY(selectedRow);
        g.setColor(Theme.withAlpha(0xD9AE64, 60));
        g.fill(new Ellipse2D.Float(x - PIECE_RADIUS - 6, y - PIECE_RADIUS - 6,
                (PIECE_RADIUS + 6) * 2f, (PIECE_RADIUS + 6) * 2f));
        g.setColor(Theme.GOLD);
        g.setStroke(new BasicStroke(2.6f));
        g.draw(new Ellipse2D.Float(x - PIECE_RADIUS - 5, y - PIECE_RADIUS - 5,
                (PIECE_RADIUS + 5) * 2f, (PIECE_RADIUS + 5) * 2f));
    }

    /** 被将军的一方，其将帅显示红色警示环。 */
    private void paintCheck(Graphics2D g) {
        if (board.getStatus().isOver() || !board.isInCheck(board.isRedToMove())) {
            return;
        }
        Point general = board.findGeneral(board.isRedToMove());
        if (general == null) {
            return;
        }
        int x = screenX(general.x);
        int y = screenY(general.y);
        g.setColor(Theme.withAlpha(0xD2402F, 210));
        g.setStroke(new BasicStroke(2.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                1f, new float[]{6f, 4f}, 0f));
        g.draw(new Ellipse2D.Float(x - PIECE_RADIUS - 4, y - PIECE_RADIUS - 4,
                (PIECE_RADIUS + 4) * 2f, (PIECE_RADIUS + 4) * 2f));
    }

    private void drawCenteredText(Graphics2D g, String text, int x, int y) {
        FontMetrics metrics = g.getFontMetrics();
        int baseline = y + (metrics.getAscent() - metrics.getDescent()) / 2;
        g.drawString(text, x - metrics.stringWidth(text) / 2, baseline);
    }

    private int originX() {
        return PAD + MARGIN;
    }

    private int originY() {
        return PAD + MARGIN;
    }

    private int screenX(int col) {
        return originX() + col * CELL;
    }

    private int screenY(int row) {
        return originY() + row * CELL;
    }
}
