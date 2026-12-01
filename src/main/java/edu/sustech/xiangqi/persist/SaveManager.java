package edu.sustech.xiangqi.persist;

import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.GameStatus;
import edu.sustech.xiangqi.model.Move;
import edu.sustech.xiangqi.model.Piece;
import edu.sustech.xiangqi.model.PieceType;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 存档管理：每个注册用户拥有独立的目录，互不可见。
 *
 * <p>文件格式（UTF-8 文本，便于人工检查）：</p>
 * <pre>
 * XIANGQI-SAVE 1
 * user=alice
 * slot=1
 * time=...
 * turn=RED
 * status=IN_PROGRESS
 * message=
 * board=rnbakabnr/9/1c5c1/p1p1p1p1p/9/9/P1P1P1P1P/1C5C1/9/RNBAKABNR
 * moves=0
 * m=7,1,7,4,-,1,红 炮二平五
 * checksum=...
 * </pre>
 *
 * <p>校验和覆盖除最后一行以外的全部内容，因此手工修改局面或棋谱都会被检测出来；
 * 载入时还会校验 FEN 结构与各棋子数量、位置是否合法。</p>
 */
public final class SaveManager {
    public static final int AUTO_SLOT = 0;
    public static final int MIN_MANUAL_SLOT = 1;
    public static final int MAX_SLOT = 3;

    private static final String MAGIC = "XIANGQI-SAVE 1";
    private static final long MAX_FILE_SIZE = 1_000_000L;

    private final Path root;

    public SaveManager() {
        this(defaultRoot());
    }

    public SaveManager(Path root) {
        this.root = root;
    }

    public static Path defaultRoot() {
        String override = System.getProperty("xiangqi.home");
        return override != null && !override.isBlank()
                ? Paths.get(override)
                : Paths.get(System.getProperty("user.home"), ".xiangqi");
    }

    public boolean hasSave(String user, int slot) {
        return Files.exists(fileOf(user, slot));
    }

    public boolean hasAutoSave(String user) {
        return hasSave(user, AUTO_SLOT);
    }

    /** 保存到指定槽位（覆盖旧存档）。 */
    public void save(String user, int slot, Board board) throws SaveException {
        checkSlot(slot);
        Path target = fileOf(user, slot);
        try {
            Files.createDirectories(target.getParent());
            String body = serialize(user, slot, board);
            String content = body + "checksum=" + sha256(body) + "\n";

            Path tmp = Files.createTempFile(target.getParent(), "save", ".tmp");
            Files.writeString(tmp, content, StandardCharsets.UTF_8);
            try {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicFailed) {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new SaveException("无法写入存档：" + e.getMessage(), e);
        }
    }

    /** 自动存档（每次落子后调用），失败不影响对局。 */
    public boolean autoSave(String user, Board board) {
        try {
            save(user, AUTO_SLOT, board);
            return true;
        } catch (SaveException e) {
            return false;
        }
    }

    /** 读取存档。文件不存在、损坏或被修改时抛出 {@link SaveException}。 */
    public Board load(String user, int slot) throws SaveException {
        checkSlot(slot);
        Path file = fileOf(user, slot);
        if (!Files.exists(file)) {
            throw new SaveException("存档不存在。");
        }
        try {
            if (Files.size(file) > MAX_FILE_SIZE) {
                throw new SaveException("存档文件异常（体积过大），可能已损坏。");
            }
            String content = Files.readString(file, StandardCharsets.UTF_8);
            return parse(content, user, slot);
        } catch (SaveException e) {
            throw e;
        } catch (IOException e) {
            throw new SaveException("无法读取存档：" + e.getMessage(), e);
        }
    }

    /** 列出该用户的所有存档，用于读取界面。 */
    public List<SaveInfo> list(String user) {
        List<SaveInfo> result = new ArrayList<>();
        for (int slot = AUTO_SLOT; slot <= MAX_SLOT; slot++) {
            Path file = fileOf(user, slot);
            if (!Files.exists(file)) {
                continue;
            }
            Instant time;
            try {
                time = Files.getLastModifiedTime(file).toInstant();
            } catch (IOException e) {
                time = Instant.EPOCH;
            }
            try {
                Board board = load(user, slot);
                String status = board.getStatus().isOver()
                        ? board.getStatus().text() + " · " + board.getStatusMessage()
                        : (board.isRedToMove() ? "红方行棋" : "黑方行棋");
                result.add(new SaveInfo(slot, time, board.getMoveCount(), status, true, ""));
            } catch (SaveException e) {
                result.add(new SaveInfo(slot, time, 0, "无法读取", false, e.getMessage()));
            }
        }
        return result;
    }

    // ------------------------------------------------------------------
    // 序列化 / 反序列化
    // ------------------------------------------------------------------

    private String serialize(String user, int slot, Board board) {
        StringBuilder sb = new StringBuilder(512);
        sb.append(MAGIC).append('\n');
        sb.append("user=").append(user).append('\n');
        sb.append("slot=").append(slot).append('\n');
        sb.append("time=").append(Instant.now()).append('\n');
        sb.append("turn=").append(board.isRedToMove() ? "RED" : "BLACK").append('\n');
        sb.append("status=").append(board.getStatus().name()).append('\n');
        sb.append("message=").append(sanitize(board.getStatusMessage())).append('\n');
        sb.append("board=").append(toFen(board)).append('\n');
        sb.append("moves=").append(board.getHistory().size()).append('\n');
        for (Move move : board.getHistory()) {
            sb.append("m=")
                    .append(move.getFromRow()).append(',')
                    .append(move.getFromCol()).append(',')
                    .append(move.getToRow()).append(',')
                    .append(move.getToCol()).append(',')
                    .append(move.getCapturedFen()).append(',')
                    .append(move.isRed() ? '1' : '0').append(',')
                    .append(sanitize(move.getNotation()))
                    .append('\n');
        }
        return sb.toString();
    }

    private Board parse(String content, String expectedUser, int expectedSlot) throws SaveException {
        String normalized = content.replace("\r\n", "\n").replace('\r', '\n');
        String[] lines = normalized.split("\n", -1);

        int last = lines.length - 1;
        while (last >= 0 && lines[last].trim().isEmpty()) {
            last--;
        }
        if (last < 0) {
            throw new SaveException("存档为空或已损坏。");
        }
        if (!lines[last].startsWith("checksum=")) {
            throw new SaveException("存档缺少校验信息，可能已损坏。");
        }
        String checksum = lines[last].substring("checksum=".length()).trim();
        StringBuilder bodyBuilder = new StringBuilder(normalized.length());
        for (int i = 0; i < last; i++) {
            bodyBuilder.append(lines[i]).append('\n');
        }
        String body = bodyBuilder.toString();
        if (!sha256(body).equalsIgnoreCase(checksum)) {
            throw new SaveException("存档校验失败：文件已被修改或损坏。");
        }

        String[] bodyLines = body.split("\n", -1);
        if (bodyLines.length == 0 || !MAGIC.equals(bodyLines[0].trim())) {
            throw new SaveException("无法识别的存档格式（或版本过旧）。");
        }

        Map<String, String> fields = new LinkedHashMap<>();
        List<String> moveLines = new ArrayList<>();
        for (int i = 1; i < bodyLines.length; i++) {
            String line = bodyLines[i];
            if (line.isEmpty()) {
                continue;
            }
            int eq = line.indexOf('=');
            if (eq <= 0) {
                throw new SaveException("存档格式错误：第 " + (i + 1) + " 行无法解析。");
            }
            String key = line.substring(0, eq);
            String value = line.substring(eq + 1);
            if ("m".equals(key)) {
                moveLines.add(value);
            } else {
                fields.put(key, value);
            }
        }

        String user = require(fields, "user");
        if (!user.equals(expectedUser)) {
            throw new SaveException("该存档属于其他用户，无法读取。");
        }
        if (!String.valueOf(expectedSlot).equals(require(fields, "slot"))) {
            throw new SaveException("存档槽位信息不一致，文件可能已被修改。");
        }

        boolean redToMove;
        String turn = require(fields, "turn");
        if ("RED".equals(turn)) {
            redToMove = true;
        } else if ("BLACK".equals(turn)) {
            redToMove = false;
        } else {
            throw new SaveException("存档中的行棋方信息无效。");
        }

        GameStatus status;
        try {
            status = GameStatus.valueOf(require(fields, "status"));
        } catch (IllegalArgumentException e) {
            throw new SaveException("存档中的对局状态无效。");
        }

        String message = fields.getOrDefault("message", "");
        Piece[][] grid = fromFen(require(fields, "board"));

        int declaredMoves;
        try {
            declaredMoves = Integer.parseInt(require(fields, "moves"));
        } catch (NumberFormatException e) {
            throw new SaveException("存档中的棋谱步数无效。");
        }
        if (declaredMoves < 0 || declaredMoves != moveLines.size() || declaredMoves > 5000) {
            throw new SaveException("存档中的棋谱数量与实际记录不一致。");
        }

        List<Move> history = new ArrayList<>(moveLines.size());
        for (String line : moveLines) {
            history.add(parseMove(line));
        }

        Board board = new Board();
        board.loadSnapshot(grid, redToMove, status, message, history);

        if (!status.isOver() && !board.hasLegalMove(redToMove)) {
            throw new SaveException("存档局面不合法：当前行棋方没有任何合法走法。");
        }
        return board;
    }

    private static Move parseMove(String value) throws SaveException {
        String[] parts = value.split(",", 7);
        if (parts.length < 7) {
            throw new SaveException("存档中的棋谱记录格式错误。");
        }
        try {
            int fromRow = Integer.parseInt(parts[0].trim());
            int fromCol = Integer.parseInt(parts[1].trim());
            int toRow = Integer.parseInt(parts[2].trim());
            int toCol = Integer.parseInt(parts[3].trim());
            String capturedText = parts[4].trim();
            boolean red = "1".equals(parts[5].trim());
            String notation = parts[6];

            if (!inside(fromRow, fromCol) || !inside(toRow, toCol)) {
                throw new SaveException("存档中的棋谱记录超出棋盘范围。");
            }
            Piece captured = null;
            if (!"-".equals(capturedText) && !capturedText.isEmpty()) {
                if (capturedText.length() != 1) {
                    throw new SaveException("存档中的吃子信息无效。");
                }
                char code = capturedText.charAt(0);
                PieceType type = PieceType.fromFen(code);
                if (type == null) {
                    throw new SaveException("存档中的吃子信息无效。");
                }
                captured = PieceType.create(Character.isUpperCase(code), type);
            }
            return new Move(fromRow, fromCol, toRow, toCol, red, captured, notation);
        } catch (NumberFormatException e) {
            throw new SaveException("存档中的棋谱记录包含非法数字。");
        }
    }

    private static Piece[][] fromFen(String fen) throws SaveException {
        String[] ranks = fen.split("/", -1);
        if (ranks.length != Board.ROWS) {
            throw new SaveException("存档中的棋盘数据不完整（应有 10 行）。");
        }
        Piece[][] grid = new Piece[Board.ROWS][Board.COLS];
        int[] redCount = new int[PieceType.values().length];
        int[] blackCount = new int[PieceType.values().length];

        for (int row = 0; row < Board.ROWS; row++) {
            int col = 0;
            for (char ch : ranks[row].toCharArray()) {
                if (Character.isDigit(ch)) {
                    col += ch - '0';
                    if (col > Board.COLS) {
                        throw new SaveException("存档中的棋盘数据超出 9 列。");
                    }
                    continue;
                }
                PieceType type = PieceType.fromFen(ch);
                if (type == null) {
                    throw new SaveException("存档中的棋盘出现未知棋子：" + ch);
                }
                if (col >= Board.COLS) {
                    throw new SaveException("存档中的棋盘数据超出 9 列。");
                }
                boolean red = Character.isUpperCase(ch);
                grid[row][col] = PieceType.create(red, type);
                if (red) {
                    redCount[type.ordinal()]++;
                } else {
                    blackCount[type.ordinal()]++;
                }
                col++;
            }
            if (col != Board.COLS) {
                throw new SaveException("存档中第 " + (row + 1) + " 行不足 9 列。");
            }
        }

        validatePosition(grid, redCount, blackCount);
        return grid;
    }

    private static void validatePosition(Piece[][] grid, int[] redCount, int[] blackCount)
            throws SaveException {
        if (redCount[PieceType.GENERAL.ordinal()] != 1 || blackCount[PieceType.GENERAL.ordinal()] != 1) {
            throw new SaveException("存档局面不合法：将帅数量不正确。");
        }
        for (PieceType type : PieceType.values()) {
            if (redCount[type.ordinal()] > Board.maxCountOf(type)
                    || blackCount[type.ordinal()] > Board.maxCountOf(type)) {
                throw new SaveException("存档局面不合法：" + type.displayName(true) + " 数量过多。");
            }
        }
        for (int row = 0; row < Board.ROWS; row++) {
            for (int col = 0; col < Board.COLS; col++) {
                Piece piece = grid[row][col];
                if (piece == null) {
                    continue;
                }
                boolean red = piece.isRed();
                switch (piece.getType()) {
                    case GENERAL, ADVISOR -> {
                        if (!edu.sustech.xiangqi.model.GeneralPiece.inPalace(row, col, red)) {
                            throw new SaveException("存档局面不合法：将帅或士不在九宫内。");
                        }
                    }
                    case ELEPHANT -> {
                        if (red ? row < 5 : row > 4) {
                            throw new SaveException("存档局面不合法：相象越过了河界。");
                        }
                    }
                    case SOLDIER -> {
                        if (red ? row > 6 : row < 3) {
                            throw new SaveException("存档局面不合法：兵卒出现在不可能的位置。");
                        }
                    }
                    default -> {
                    }
                }
            }
        }
    }

    private static String toFen(Board board) {
        StringBuilder sb = new StringBuilder(128);
        for (int row = 0; row < Board.ROWS; row++) {
            int empty = 0;
            for (int col = 0; col < Board.COLS; col++) {
                Piece piece = board.getPieceAt(row, col);
                if (piece == null) {
                    empty++;
                    continue;
                }
                if (empty > 0) {
                    sb.append(empty);
                    empty = 0;
                }
                sb.append(piece.getFenChar());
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

    private static String require(Map<String, String> fields, String key) throws SaveException {
        String value = fields.get(key);
        if (value == null) {
            throw new SaveException("存档缺少必要字段：" + key);
        }
        return value;
    }

    private static void checkSlot(int slot) throws SaveException {
        if (slot < AUTO_SLOT || slot > MAX_SLOT) {
            throw new SaveException("无效的存档槽位：" + slot);
        }
    }

    private static boolean inside(int row, int col) {
        return row >= 0 && row < Board.ROWS && col >= 0 && col < Board.COLS;
    }

    private static String sanitize(String text) {
        if (text == null) {
            return "";
        }
        return text.replace('\n', ' ').replace('\r', ' ').trim();
    }

    private Path fileOf(String user, int slot) {
        return userDir(user).resolve("slot" + slot + ".sav");
    }

    private Path userDir(String user) {
        String safe = user == null ? "" : user.trim().toLowerCase(Locale.ROOT);
        if (safe.isEmpty() || !safe.matches("[\\p{L}\\p{N}_-]{2,16}")) {
            throw new IllegalArgumentException("非法用户名：" + user);
        }
        return root.resolve("saves").resolve(safe);
    }

    private static String sha256(String text) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                sb.append(Character.forDigit((b >> 4) & 0xF, 16));
                sb.append(Character.forDigit(b & 0xF, 16));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }
}
