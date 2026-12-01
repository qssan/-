package edu.sustech.xiangqi.controller;

import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.Piece;
import edu.sustech.xiangqi.view.BoardPanel;

import javax.swing.SwingUtilities;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * 处理鼠标点击：选中棋子、显示合法落点、执行移动。
 * <p>所有规则判断都交给 {@link Board}，控制器只维护“当前选中”这一份界面状态。</p>
 */
public class ChessController extends MouseAdapter {
    /** 对局变化的回调，由窗口负责刷新界面、存档与胜负提示。 */
    public interface Listener {
        void onGameChanged();

        void onIllegalMove(String message);
    }

    private final Board board;
    private final BoardPanel boardPanel;
    private final Listener listener;

    private int selectedRow = -1;
    private int selectedCol = -1;

    public ChessController(Board board, BoardPanel boardPanel, Listener listener) {
        this.board = board;
        this.boardPanel = boardPanel;
        this.listener = listener;
    }

    @Override
    public void mouseClicked(MouseEvent event) {
        if (SwingUtilities.isRightMouseButton(event)) {
            clearSelection();
            return;
        }
        if (!SwingUtilities.isLeftMouseButton(event)) {
            return;
        }
        Point position = boardPanel.getIntersectionAt(event.getX(), event.getY());
        if (position != null) {
            handleClick(position.y, position.x);
        }
    }

    private void handleClick(int row, int col) {
        if (board.getStatus().isOver()) {
            listener.onIllegalMove("对局已经结束，点击“新游戏”重新开始。");
            return;
        }

        if (row == selectedRow && col == selectedCol) {
            clearSelection();
            return;
        }

        Piece clickedPiece = board.getPieceAt(row, col);

        if (selectedRow < 0) {
            if (clickedPiece == null) {
                return;
            }
            if (clickedPiece.isRed() != board.isRedToMove()) {
                listener.onIllegalMove("现在轮到" + (board.isRedToMove() ? "红方" : "黑方") + "行棋。");
                return;
            }
            select(row, col);
            return;
        }

        Piece selectedPiece = board.getPieceAt(selectedRow, selectedCol);
        if (clickedPiece != null && selectedPiece != null
                && clickedPiece.isRed() == selectedPiece.isRed()) {
            select(row, col);
            return;
        }

        if (board.tryMove(selectedRow, selectedCol, row, col)) {
            clearSelection();
            listener.onGameChanged();
        } else {
            listener.onIllegalMove("该走法不符合规则，请重新选择落点。");
        }
    }

    private void select(int row, int col) {
        selectedRow = row;
        selectedCol = col;
        boardPanel.showSelection(row, col);
        boardPanel.showLegalTargets(board.legalTargets(row, col));
    }

    /** 取消选中，并清除高亮。 */
    public void clearSelection() {
        selectedRow = -1;
        selectedCol = -1;
        boardPanel.clearSelection();
    }

    public boolean hasSelection() {
        return selectedRow >= 0;
    }
}
