package edu.sustech.xiangqi;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * 存档。
 *
 * <p>没有加密，也没有校验和，就是一个能看懂的文本文件。文件长这样：</p>
 * <pre>
 * turn=red
 * over=false
 * result=
 * message=
 * b=rnbakabnr
 * b=9
 * ...
 * moves=2
 * m=7,7,7,4,C,-,红 炮二平五
 * </pre>
 *
 * <p>存档放在：用户目录/.xiangqi-simple/用户名/save0.txt ~ save3.txt，
 * 其中 save0.txt 是自动存档。</p>
 */
public class SaveFile {

    public static File file(String user, int slot) {
        File dir = new File(System.getProperty("user.home"), ".xiangqi-simple");
        dir = new File(dir, user);
        return new File(dir, "save" + slot + ".txt");
    }

    public static boolean exists(String user, int slot) {
        return file(user, slot).exists();
    }

    /** 把当前局面写进文件。 */
    public static void save(String user, int slot, Board board) throws Exception {
        List<String> lines = new ArrayList<String>();
        lines.add("turn=" + (board.redTurn ? "red" : "black"));
        lines.add("over=" + board.gameOver);
        lines.add("result=" + board.result);
        lines.add("message=" + board.message);

        // 十行棋盘，空位用点表示
        for (int r = 0; r < Board.ROWS; r++) {
            String row = "b=";
            for (int c = 0; c < Board.COLS; c++) {
                char p = board.grid[r][c];
                row = row + (p == 0 ? '.' : p);
            }
            lines.add(row);
        }

        // 棋谱
        lines.add("moves=" + board.history.size());
        for (int i = 0; i < board.history.size(); i++) {
            Move m = board.history.get(i);
            String captured = (m.captured == 0) ? "-" : String.valueOf(m.captured);
            lines.add("m=" + m.fromRow + "," + m.fromCol + "," + m.toRow + "," + m.toCol
                    + "," + m.piece + "," + captured + "," + m.text);
        }

        File f = file(user, slot);
        File dir = f.getParentFile();
        if (dir != null) {
            dir.mkdirs();
        }
        Files.write(f.toPath(), lines, StandardCharsets.UTF_8);
    }

    /** 从文件里读出一局棋。文件不对就抛出带中文说明的异常。 */
    public static Board load(String user, int slot) throws Exception {
        File f = file(user, slot);
        if (!f.exists()) {
            throw new Exception("没有找到这个存档。");
        }
        try {
            return read(f);
        } catch (NumberFormatException e) {
            throw new Exception("存档文件坏了，读不出来。");
        } catch (IndexOutOfBoundsException e) {
            throw new Exception("存档文件坏了，读不出来。");
        } catch (java.io.IOException e) {
            throw new Exception("读取文件出错：" + e.getMessage());
        }
    }

    private static Board read(File f) throws Exception {
        List<String> lines = Files.readAllLines(f.toPath(), StandardCharsets.UTF_8);

        Board board = new Board();
        ArrayList<String> boardRows = new ArrayList<String>();
        int moveCount = -1;

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.startsWith("turn=")) {
                board.redTurn = line.substring(5).trim().equals("red");
            } else if (line.startsWith("over=")) {
                board.gameOver = line.substring(5).trim().equals("true");
            } else if (line.startsWith("result=")) {
                board.result = line.substring(7);
            } else if (line.startsWith("message=")) {
                board.message = line.substring(8);
            } else if (line.startsWith("moves=")) {
                moveCount = Integer.parseInt(line.substring(6).trim());
            } else if (line.startsWith("m=")) {
                board.history.add(parseMove(line.substring(2)));
            } else if (line.startsWith("b=")) {
                boardRows.add(line.substring(2));
            }
        }

        if (boardRows.size() != Board.ROWS) {
            throw new Exception("存档坏了：棋盘应该是 10 行。");
        }
        for (int r = 0; r < Board.ROWS; r++) {
            String row = boardRows.get(r);
            if (row.length() != Board.COLS) {
                throw new Exception("存档坏了：有一行不是 9 格。");
            }
            for (int c = 0; c < Board.COLS; c++) {
                char p = row.charAt(c);
                if (p == '.') {
                    board.grid[r][c] = 0;
                } else if ("rnbakcpRNBAKCP".indexOf(p) >= 0) {
                    board.grid[r][c] = p;
                } else {
                    throw new Exception("存档坏了：出现了不认识的棋子 " + p);
                }
            }
        }

        if (moveCount >= 0 && moveCount != board.history.size()) {
            throw new Exception("存档坏了：棋谱步数对不上。");
        }
        return board;
    }

    /** 一行棋谱："7,7,7,4,C,-,红 炮二平五" */
    private static Move parseMove(String text) throws Exception {
        String[] parts = text.split(",", 7);
        if (parts.length < 7) {
            throw new Exception("存档坏了：棋谱格式不对。");
        }
        int fromRow = Integer.parseInt(parts[0].trim());
        int fromCol = Integer.parseInt(parts[1].trim());
        int toRow = Integer.parseInt(parts[2].trim());
        int toCol = Integer.parseInt(parts[3].trim());

        if (fromRow < 0 || fromRow >= Board.ROWS || fromCol < 0 || fromCol >= Board.COLS
                || toRow < 0 || toRow >= Board.ROWS || toCol < 0 || toCol >= Board.COLS) {
            throw new Exception("存档坏了：棋谱跑到棋盘外面去了。");
        }

        char piece = parts[4].trim().charAt(0);
        String capturedText = parts[5].trim();
        char captured = capturedText.equals("-") ? 0 : capturedText.charAt(0);
        return new Move(fromRow, fromCol, toRow, toCol, piece, captured, parts[6]);
    }
}
