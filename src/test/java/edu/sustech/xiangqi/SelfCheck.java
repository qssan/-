package edu.sustech.xiangqi;

import edu.sustech.xiangqi.auth.AuthException;
import edu.sustech.xiangqi.auth.UserStore;
import edu.sustech.xiangqi.controller.ChessController;
import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.GameStatus;
import edu.sustech.xiangqi.model.Piece;
import edu.sustech.xiangqi.model.PieceType;
import edu.sustech.xiangqi.persist.SaveException;
import edu.sustech.xiangqi.persist.SaveManager;
import edu.sustech.xiangqi.view.BoardPanel;

import java.awt.Point;
import java.awt.event.MouseEvent;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

/**
 * 无界面自检程序：覆盖走法规则、将军/将死/困毙、悔棋、存读档与损坏检测。
 * <p>运行方式（不需要 JUnit）：{@code java -cp target/classes edu.sustech.xiangqi.SelfCheck}</p>
 */
public final class SelfCheck {

    private static int passed;
    private static int failed;
    private static final List<String> FAILURES = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));

        initialPosition();
        movementRules();
        turnAndCapture();
        checkAndGameEnd();
        undoAndHistory();
        notation();
        clickFlow();
        saveAndLoad();
        corruptedSaves();
        accounts();

        System.out.println();
        System.out.println("passed=" + passed + " failed=" + failed);
        for (String failure : FAILURES) {
            System.out.println("  FAILED: " + failure);
        }
        if (failed > 0) {
            System.exit(1);
        }
    }

    // ------------------------------------------------------------------
    // 用例
    // ------------------------------------------------------------------

    private static void initialPosition() {
        Board board = new Board();
        int pieces = 0;
        for (int row = 0; row < Board.ROWS; row++) {
            for (int col = 0; col < Board.COLS; col++) {
                if (board.getPieceAt(row, col) != null) {
                    pieces++;
                }
            }
        }
        eq("initial piece count", 32, pieces);
        eq("red general col", 4, board.findGeneral(true).x);
        eq("red general row", 9, board.findGeneral(true).y);
        eq("black general row", 0, board.findGeneral(false).y);
        eq("red moves first", true, board.isRedToMove());
        eq("status", GameStatus.IN_PROGRESS, board.getStatus());

        eq("red rook moves", 2, board.legalTargets(9, 0).size());
        eq("red horse moves", 2, board.legalTargets(9, 1).size());
        eq("red elephant moves", 2, board.legalTargets(9, 2).size());
        eq("red advisor moves", 1, board.legalTargets(9, 3).size());
        eq("red general moves", 1, board.legalTargets(9, 4).size());
        eq("red cannon moves", 12, board.legalTargets(7, 1).size());
        eq("red soldier moves", 1, board.legalTargets(6, 0).size());

        int total = 0;
        for (int col = 0; col < Board.COLS; col++) {
            total += board.legalTargets(9, col).size();
        }
        for (int col : new int[]{1, 7}) {
            total += board.legalTargets(7, col).size();
        }
        for (int col : new int[]{0, 2, 4, 6, 8}) {
            total += board.legalTargets(6, col).size();
        }
        eq("red opening moves", 44, total);
    }

    private static void movementRules() {
        Board board;

        // 车：直线，路径不能有棋子
        board = pos().put(9, 3, 'K').put(0, 4, 'k').put(5, 0, 'R').build(true);
        check("rook straight move", board.isLegalMove(5, 0, 5, 4));
        check("rook diagonal rejected", !board.isLegalMove(5, 0, 4, 1));

        board = pos().put(9, 3, 'K').put(0, 4, 'k').put(5, 0, 'R').put(5, 2, 'p').build(true);
        check("rook blocked by piece", !board.isLegalMove(5, 0, 5, 4));
        check("rook captures blocker", board.isLegalMove(5, 0, 5, 2));

        // 炮：移动不能有阻挡，吃子必须隔一个
        board = pos().put(9, 4, 'K').put(0, 4, 'k').put(5, 0, 'C').put(5, 8, 'r').build(true);
        check("cannon moves without screen", board.isLegalMove(5, 0, 5, 4));
        check("cannon cannot capture without screen", !board.isLegalMove(5, 0, 5, 8));

        board = pos().put(9, 4, 'K').put(0, 4, 'k').put(5, 0, 'C').put(5, 4, 'p')
                .put(5, 8, 'r').build(true);
        check("cannon captures over one screen", board.isLegalMove(5, 0, 5, 8));
        check("cannon cannot move past screen", !board.isLegalMove(5, 0, 5, 6));

        board = pos().put(9, 4, 'K').put(0, 4, 'k').put(5, 0, 'C').put(5, 4, 'p')
                .put(5, 6, 'p').put(5, 8, 'r').build(true);
        check("cannon rejects two screens", !board.isLegalMove(5, 0, 5, 8));

        // 马：走日字，蹩马腿
        board = pos().put(9, 3, 'K').put(0, 4, 'k').put(5, 4, 'N').build(true);
        check("horse legal jump", board.isLegalMove(5, 4, 3, 5));
        check("horse straight rejected", !board.isLegalMove(5, 4, 5, 6));

        board = pos().put(9, 3, 'K').put(0, 4, 'k').put(5, 4, 'N').put(4, 4, 'p').build(true);
        check("horse leg blocked", !board.isLegalMove(5, 4, 3, 5));
        check("horse other direction still legal", board.isLegalMove(5, 4, 4, 6));

        // 相：斜走两格，不能过河，塞象眼
        board = pos().put(9, 4, 'K').put(0, 4, 'k').put(9, 2, 'B').build(true);
        check("elephant legal move", board.isLegalMove(9, 2, 7, 4));
        board = pos().put(9, 4, 'K').put(0, 4, 'k').put(9, 2, 'B').put(8, 3, 'p').build(true);
        check("elephant eye blocked", !board.isLegalMove(9, 2, 7, 4));
        board = pos().put(9, 4, 'K').put(0, 4, 'k').put(5, 2, 'B').build(true);
        check("elephant cannot cross river", !board.isLegalMove(5, 2, 3, 4));

        // 仕：斜走一格，不能出九宫
        board = pos().put(9, 4, 'K').put(0, 4, 'k').put(9, 3, 'A').build(true);
        check("advisor legal move", board.isLegalMove(9, 3, 8, 4));
        check("advisor stays in palace", !board.isLegalMove(9, 3, 8, 2));

        // 将：九宫一步；将帅不能照面
        board = pos().put(9, 4, 'K').put(0, 4, 'k').put(5, 4, 'R').build(true);
        check("general one step", board.isLegalMove(9, 4, 8, 4));
        check("general cannot leave palace", !board.isLegalMove(9, 4, 9, 6));
        check("blocking rook may not expose generals", !board.isLegalMove(5, 4, 5, 5));

        // 兵：只能向前，过河后才能横走，永不后退
        board = pos().put(9, 3, 'K').put(0, 4, 'k').put(6, 4, 'P').build(true);
        check("soldier forward", board.isLegalMove(6, 4, 5, 4));
        check("soldier never backwards", !board.isLegalMove(6, 4, 7, 4));
        check("soldier sideways only after river", !board.isLegalMove(6, 4, 6, 3));

        board = pos().put(9, 3, 'K').put(0, 4, 'k').put(4, 4, 'P').build(true);
        check("crossed soldier sideways", board.isLegalMove(4, 4, 4, 3));
        check("crossed soldier cannot retreat", !board.isLegalMove(4, 4, 5, 4));

        board = pos().put(9, 3, 'K').put(0, 4, 'k').put(3, 0, 'p').build(false);
        check("black soldier forward", board.isLegalMove(3, 0, 4, 0));
        check("black soldier backwards rejected", !board.isLegalMove(3, 0, 2, 0));

        // 不能吃己方棋子
        board = pos().put(9, 4, 'K').put(0, 4, 'k').put(5, 0, 'R').put(5, 2, 'P').build(true);
        check("cannot capture own piece", !board.isLegalMove(5, 0, 5, 2));
    }

    private static void turnAndCapture() {
        Board board = new Board();
        check("black cannot move first", !board.tryMove(0, 0, 1, 0));
        check("red moves first", board.tryMove(6, 0, 5, 0));
        check("red cannot move twice", !board.tryMove(6, 2, 5, 2));
        check("black moves after red", board.tryMove(3, 0, 4, 0));
        eq("history size", 2, board.getMoveCount());
        eq("turn back to red", true, board.isRedToMove());

        Board capture = pos().put(9, 4, 'K').put(0, 4, 'k').put(5, 0, 'R').put(5, 4, 'p').build(true);
        check("capture executed", capture.tryMove(5, 0, 5, 4));
        check("captured piece removed", capture.getPieceAt(5, 4) != null
                && capture.getPieceAt(5, 4).isRed());
        eq("capture recorded", 1, capture.getMoveCount());
        check("capture flag", capture.getLastMove().isCapture());
    }

    private static void checkAndGameEnd() {
        // 将军
        Board board = pos().put(9, 3, 'K').put(0, 4, 'k').put(0, 0, 'R').build(false);
        check("black is in check", board.isInCheck(false));

        // 将死：红车(1,0)封住第 1 行，红车走到(0,8)将军
        board = pos().put(9, 3, 'K').put(0, 4, 'k').put(1, 0, 'R').put(3, 8, 'R').build(true);
        check("mate move executed", board.tryMove(3, 8, 0, 8));
        eq("checkmate status", GameStatus.RED_WIN, board.getStatus());
        eq("checkmate message", "将死", board.getStatusMessage());

        // 困毙：红兵前进后，黑将无路可走且没有被将军
        board = pos().put(9, 4, 'K').put(0, 3, 'k').put(1, 0, 'R').put(2, 4, 'P').build(true);
        check("stalemate move executed", board.tryMove(2, 4, 1, 4));
        eq("stalemate status", GameStatus.RED_WIN, board.getStatus());
        eq("stalemate message", "困毙", board.getStatusMessage());

        // 认输与和棋
        board = new Board();
        board.resign(true);
        eq("red resigns", GameStatus.BLACK_WIN, board.getStatus());
        check("cannot move after resign", !board.tryMove(6, 0, 5, 0));

        board = new Board();
        board.agreeDraw();
        eq("draw by agreement", GameStatus.DRAW, board.getStatus());
        eq("draw message", "双方同意和棋", board.getStatusMessage());

        // 将军提示（非结束）
        board = pos().put(9, 3, 'K').put(0, 4, 'k').put(0, 0, 'R').build(true);
        // 红方走子保持将军：车(0,0) -> (0,1)
        check("check move", board.tryMove(0, 0, 0, 1));
        eq("check message", "将军", board.getStatusMessage());
        eq("check status", GameStatus.IN_PROGRESS, board.getStatus());
    }

    private static void undoAndHistory() {
        Board board = new Board();
        String start = fen(board);
        board.tryMove(6, 0, 5, 0);
        board.tryMove(3, 0, 4, 0);
        eq("two moves recorded", 2, board.getMoveCount());
        eq("last move notation", "黑 卒1进1", board.getLastMove().getNotation());

        check("undo black", board.undo());
        eq("turn after undo", false, board.isRedToMove());
        check("undo red", board.undo());
        eq("board restored", start, fen(board));
        eq("history cleared", 0, board.getMoveCount());
        eq("turn restored", true, board.isRedToMove());
        check("nothing to undo", !board.undo());

        // 悔棋恢复被吃棋子
        Board capture = pos().put(9, 4, 'K').put(0, 4, 'k').put(5, 0, 'R').put(5, 4, 'p').build(true);
        capture.tryMove(5, 0, 5, 4);
        capture.undo();
        check("captured piece restored", capture.getPieceAt(5, 4) != null
                && !capture.getPieceAt(5, 4).isRed());
        check("mover returned", capture.getPieceAt(5, 0) != null
                && capture.getPieceAt(5, 0).isRed());

        // 终局后悔棋可以继续
        Board mate = pos().put(9, 3, 'K').put(0, 4, 'k').put(1, 0, 'R').put(3, 8, 'R').build(true);
        mate.tryMove(3, 8, 0, 8);
        eq("mate reached", GameStatus.RED_WIN, mate.getStatus());
        check("undo after mate", mate.undo());
        eq("status reopened", GameStatus.IN_PROGRESS, mate.getStatus());
    }

    private static void notation() {
        Board board = new Board();
        board.tryMove(7, 7, 7, 4);
        eq("cannon notation", "红 炮二平五", board.getLastMove().getNotation());

        board = new Board();
        board.tryMove(6, 0, 5, 0);
        board.tryMove(0, 1, 2, 2);
        eq("horse notation", "黑 马2进3", board.getLastMove().getNotation());

        board = new Board();
        board.tryMove(9, 1, 7, 2);
        eq("red horse notation", "红 马八进七", board.getLastMove().getNotation());
    }

    private static void clickFlow() {
        Board board = new Board();
        BoardPanel panel = new BoardPanel(board);
        int[] changes = {0};
        String[] message = {""};
        ChessController controller = new ChessController(board, panel, new ChessController.Listener() {
            @Override
            public void onGameChanged() {
                changes[0]++;
            }

            @Override
            public void onIllegalMove(String text) {
                message[0] = text;
            }
        });

        click(controller, panel, 4, 4);
        check("click on empty point ignored", !controller.hasSelection());

        click(controller, panel, 0, 0);
        check("wrong side warned", message[0].contains("红方"));
        check("no selection on wrong side", !controller.hasSelection());

        click(controller, panel, 6, 0);
        check("click selects own piece", controller.hasSelection());

        click(controller, panel, 5, 0);
        eq("click applies move", 1, board.getMoveCount());
        eq("listener notified once", 1, changes[0]);
        check("selection cleared after move", !controller.hasSelection());

        click(controller, panel, 0, 0);
        check("selecting black piece after turn change", controller.hasSelection());
        rightClick(controller, panel, 0, 0);
        check("right click clears selection", !controller.hasSelection());
    }

    private static void click(ChessController controller, BoardPanel panel, int row, int col) {
        controller.mouseClicked(mouse(panel, row, col, MouseEvent.BUTTON1));
    }

    private static void rightClick(ChessController controller, BoardPanel panel, int row, int col) {
        controller.mouseClicked(mouse(panel, row, col, MouseEvent.BUTTON3));
    }

    private static MouseEvent mouse(BoardPanel panel, int row, int col, int button) {
        Point point = panel.screenPosition(row, col);
        return new MouseEvent(panel, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0,
                point.x, point.y, 1, false, button);
    }

    private static void saveAndLoad() throws Exception {
        Path dir = Files.createTempDirectory("xiangqi-test");
        SaveManager manager = new SaveManager(dir);
        String user = "tester";

        Board board = new Board();
        board.tryMove(7, 7, 7, 4);
        board.tryMove(0, 1, 2, 2);
        board.tryMove(9, 7, 7, 6);

        manager.save(user, 1, board);
        check("save file exists", manager.hasSave(user, 1));
        eq("save count", 1, manager.list(user).size());
        check("save info valid", manager.list(user).get(0).valid());

        Board loaded = manager.load(user, 1);
        eq("board restored from save", fen(board), fen(loaded));
        eq("turn restored from save", board.isRedToMove(), loaded.isRedToMove());
        eq("history restored", board.getMoveCount(), loaded.getMoveCount());
        eq("last notation restored", board.getLastMove().getNotation(),
                loaded.getLastMove().getNotation());

        // 读档后继续走子，结果与原局一致
        check("continue black", board.tryMove(3, 0, 4, 0));
        check("continue red", board.tryMove(6, 2, 5, 2));
        check("loaded continue black", loaded.tryMove(3, 0, 4, 0));
        check("loaded continue red", loaded.tryMove(6, 2, 5, 2));
        eq("same position after continuing", fen(board), fen(loaded));

        // 覆盖存档
        manager.save(user, 1, board);
        eq("overwritten move count", board.getMoveCount(), manager.load(user, 1).getMoveCount());

        // 自动存档槽
        check("auto save", manager.autoSave(user, board));
        check("auto save exists", manager.hasAutoSave(user));
        eq("auto save moves", board.getMoveCount(),
                manager.load(user, SaveManager.AUTO_SLOT).getMoveCount());

        // 其他用户不可读取
        boolean rejected = false;
        try {
            manager.load("other", 1);
        } catch (SaveException e) {
            rejected = true;
        }
        check("other user rejected", rejected);

        // 终局存档
        Board finished = pos().put(9, 4, 'K').put(0, 4, 'k').build(true);
        finished.resign(true);
        manager.save(user, 2, finished);
        Board reloaded = manager.load(user, 2);
        eq("finished status restored", GameStatus.BLACK_WIN, reloaded.getStatus());
        eq("finished message restored", "红方认输", reloaded.getStatusMessage());
    }

    private static void corruptedSaves() throws Exception {
        Path dir = Files.createTempDirectory("xiangqi-corrupt");
        SaveManager manager = new SaveManager(dir);
        String user = "tester";

        Board board = new Board();
        board.tryMove(7, 7, 7, 4);
        board.tryMove(0, 1, 2, 2);
        manager.save(user, 1, board);
        Path file = dir.resolve("saves").resolve(user).resolve("slot1.sav");
        String original = Files.readString(file, StandardCharsets.UTF_8);

        // 1) 修改局面但不改校验和
        Files.writeString(file, original.replace("turn=RED", "turn=BLK"), StandardCharsets.UTF_8);
        check("modified file detected", fails(manager, user, 1));

        // 2) 截断文件
        Files.writeString(file, original.substring(0, original.length() / 2), StandardCharsets.UTF_8);
        check("truncated file detected", fails(manager, user, 1));

        // 3) 重新计算校验和，但局面不合法（缺少黑将）
        String body = bodyOf(original).replaceFirst("board=[^\\n]*", "board=rnba1abnr/9/9/9/9/9/9/9/9/RNBAKABNR");
        Files.writeString(file, body + "checksum=" + sha256(body) + "\n", StandardCharsets.UTF_8);
        check("illegal position detected", fails(manager, user, 1));

        // 4) 校验和正确，但槽位信息被改动
        body = bodyOf(original).replace("slot=1", "slot=2");
        Files.writeString(file, body + "checksum=" + sha256(body) + "\n", StandardCharsets.UTF_8);
        check("slot mismatch detected", fails(manager, user, 1));

        // 5) 校验和正确，但步数不一致
        body = bodyOf(original).replace("moves=2", "moves=7");
        Files.writeString(file, body + "checksum=" + sha256(body) + "\n", StandardCharsets.UTF_8);
        check("move count mismatch detected", fails(manager, user, 1));

        // 6) 提示信息可展示
        Files.writeString(file, original.replace("turn=RED", "turn=BLK"), StandardCharsets.UTF_8);
        String message = "";
        try {
            manager.load(user, 1);
        } catch (SaveException e) {
            message = e.getMessage();
        }
        check("error message provided", message != null && !message.isEmpty());
        System.out.println("  corrupted save message: " + message);
    }

    private static void accounts() throws Exception {
        Path dir = Files.createTempDirectory("xiangqi-users");
        UserStore store = new UserStore(dir.resolve("users.txt"));

        store.register("Alice", "secret".toCharArray(), "secret".toCharArray());
        check("account registered", store.exists("alice"));
        check("login works", store.login("alice", "secret".toCharArray()) != null);

        boolean duplicate = false;
        try {
            store.register("ALICE", "other".toCharArray(), "other".toCharArray());
        } catch (AuthException e) {
            duplicate = true;
        }
        check("duplicate name rejected", duplicate);

        boolean wrongPassword = false;
        try {
            store.login("alice", "wrong".toCharArray());
        } catch (AuthException e) {
            wrongPassword = true;
        }
        check("wrong password rejected", wrongPassword);

        // 重新打开后仍可登录
        UserStore reopened = new UserStore(dir.resolve("users.txt"));
        check("account persists", reopened.login("alice", "secret".toCharArray()) != null);
        check("password not stored in plain text",
                !Files.readString(dir.resolve("users.txt"), StandardCharsets.UTF_8).contains("secret"));
    }

    // ------------------------------------------------------------------
    // 工具
    // ------------------------------------------------------------------

    private static boolean fails(SaveManager manager, String user, int slot) {
        try {
            manager.load(user, slot);
            return false;
        } catch (SaveException e) {
            return true;
        }
    }

    private static String bodyOf(String content) {
        int index = content.lastIndexOf("checksum=");
        return content.substring(0, index);
    }

    private static String sha256(String text) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] bytes = digest.digest(text.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    private static String fen(Board board) {
        StringBuilder sb = new StringBuilder();
        for (int row = 0; row < Board.ROWS; row++) {
            int empty = 0;
            for (int col = 0; col < Board.COLS; col++) {
                Piece piece = board.getPieceAt(row, col);
                if (piece == null) {
                    empty++;
                } else {
                    if (empty > 0) {
                        sb.append(empty);
                        empty = 0;
                    }
                    sb.append(piece.getFenChar());
                }
            }
            if (empty > 0) {
                sb.append(empty);
            }
            if (row < Board.ROWS - 1) {
                sb.append('/');
            }
        }
        return sb.toString();
    }

    private static Pos pos() {
        return new Pos();
    }

    /** 构造测试局面的小工具。 */
    private static final class Pos {
        private final Piece[][] grid = new Piece[Board.ROWS][Board.COLS];

        Pos put(int row, int col, char code) {
            PieceType type = PieceType.fromFen(code);
            grid[row][col] = PieceType.create(Character.isUpperCase(code), type);
            return this;
        }

        Board build(boolean redToMove) {
            Board board = new Board();
            board.loadSnapshot(grid, redToMove, GameStatus.IN_PROGRESS, "", new ArrayList<>());
            return board;
        }
    }

    private static void check(String name, boolean condition) {
        if (condition) {
            passed++;
        } else {
            failed++;
            FAILURES.add(name);
        }
    }

    private static void eq(String name, Object expected, Object actual) {
        boolean same = expected == null ? actual == null : expected.equals(actual);
        if (same) {
            passed++;
        } else {
            failed++;
            FAILURES.add(name + " expected=" + expected + " actual=" + actual);
        }
    }

    private SelfCheck() {
    }

}
