package edu.sustech.xiangqi;

/**
 * 一步棋的记录。
 * 悔棋的时候靠它把棋子放回原位，存档的时候也要把它写到文件里。
 */
public class Move {

    public int fromRow;      // 起点：第几行
    public int fromCol;      // 起点：第几列
    public int toRow;        // 终点：第几行
    public int toCol;        // 终点：第几列
    public char piece;       // 走的是哪个棋子，比如 'R' 是红车，'n' 是黑马
    public char captured;    // 吃掉了什么棋子，没吃子就是 0
    public String text;      // 中文记谱，比如 "红 炮二平五"

    public Move(int fromRow, int fromCol, int toRow, int toCol,
                char piece, char captured, String text) {
        this.fromRow = fromRow;
        this.fromCol = fromCol;
        this.toRow = toRow;
        this.toCol = toCol;
        this.piece = piece;
        this.captured = captured;
        this.text = text;
    }
}
