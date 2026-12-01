# 中国象棋（简单版）

CS109《计算机程序设计基础》课程项目：用 **Java + Swing** 写的中国象棋。

这一版特意写得很简单：**一个包、8 个文件、没有加密、没有复杂框架**，适合初学者阅读和修改。
原来那版（分层架构 + PBKDF2 + SHA-256 校验和）还在 git 里，见最后一节。

![主界面](docs/screenshot-simple.png)

## 1. 功能

- 完整走法：车、马、炮、相/象、仕/士、帅/将、兵/卒，全部规则都实现了
- 吃子、将军、将死、困毙、认输、协议和棋
- Swing 图形界面：点击落子，画出棋盘、九宫、楚河汉界
- 登录：注册 / 登录 / 游客试玩（游客不能存读档）
- 存档：3 个手动存档位 + 1 个自动存档位，纯文本文件
- 合法落点用绿点提示，可以吃子的地方画绿圈
- 上一步棋用光晕和方框标出来
- 中文记谱（"红 炮二平五"），右侧显示完整棋谱
- 悔棋（被将死、认输以后也可以悔棋接着下）
- 每走一步自动存档，下次登录会问要不要接着上一局

## 2. 运行

需要 **JDK 17 或更高**。

```bash
# 方式一：Maven
mvn clean package
java -jar target/xiangqi-1.0.0.jar

# 方式二：只用 JDK
run.bat          # Windows
./run.sh         # macOS / Linux
```

用 IntelliJ IDEA 打开本文件夹（有 `pom.xml`，会当成 Maven 工程），
运行 `src/main/java/edu/sustech/xiangqi/Main.java` 的 `main` 方法即可。

## 3. 代码怎么看

| 文件 | 作用 | 行数 |
| --- | --- | --- |
| `Main.java` | 程序入口：先登录，再打开棋盘窗口 | 32 |
| `Board.java` | **棋盘和全部规则**，最重要，建议先看 | 465 |
| `Move.java` | 一步棋的记录（悔棋和存档要用） | 24 |
| `BoardPanel.java` | 画棋盘 + 处理鼠标点击 | 317 |
| `GameFrame.java` | 主窗口：右边的信息栏、按钮、菜单 | 511 |
| `LoginDialog.java` | 登录 / 注册 / 游客的小对话框 | 71 |
| `Users.java` | 账号：读写 `users.txt` | 112 |
| `SaveFile.java` | 存档：读写 `save0~3.txt` | 162 |

一共约 1700 行（旧版是 3600 多行）。

阅读顺序建议：`Main` → `Board`（先看 `reset` 和 `tryMove`）→ `BoardPanel`（看 `handleClick`）→ 其它。

### 棋盘是怎么表示的

没有 7 个棋子类，就是一个字符数组：

```java
char[][] grid = new char[10][9];
// 0 = 空
// 大写 = 红方：K 帅  A 仕  B 相  N 马  R 车  C 炮  P 兵
// 小写 = 黑方：k 将  a 士  b 象  n 马  r 车  c 炮  p 卒
```

第 0 行在最上面（黑方），第 9 行在最下面（红方）。

### 走法是怎么判断的

`Board.canMove` 里一个 `switch` 管七种棋子：

```java
switch (Character.toLowerCase(p)) {
    case 'r':   // 车：直线，中间不能有棋子
        ...
    case 'c':   // 炮：吃子必须隔一个
        ...
}
```

"不能走完让自己被将军"这一条放在 `Board.isLegalMove` 里，用一个很土但好用的办法：
**先假装走一步，检查一下，再把棋子放回去**。所以七个棋子都自动遵守这条规则。

## 4. 数据文件

都放在用户目录下的 `.xiangqi-simple` 文件夹：

```
~/.xiangqi-simple/
├── users.txt               # 账号，一行一个：用户名|密码
└── <用户名>/
    ├── save0.txt           # 自动存档
    ├── save1.txt
    ├── save2.txt
    └── save3.txt
```

存档就是能看懂的文本：

```
turn=red
over=false
result=
message=
b=rnbakabnr
b=9
b=1c5c1
...
moves=1
m=7,7,7,4,C,-,红 炮二平五
```

读档时会检查：棋盘是 10 行、每行 9 格、棋谱条数对得上。文件坏了就弹一句中文提示，不会崩溃。

## 5. 注意

**密码是明文保存的**（`users.txt` 里直接能看到 `Alice|secret`）。
这样写只是为了让代码简单好懂，**千万不要用在真正的网站上**。

## 6. 想改点什么

| 想改的东西 | 去哪里改 |
| --- | --- |
| 界面配色 | `BoardPanel` 顶部的颜色常量、`GameFrame` 里的 `new Color(...)` |
| 棋盘大小 | `BoardPanel.CELL`（改大一点棋盘就变大） |
| 走法规则 | `Board.canMove` |
| 记谱方式 | `Board.notation` |
| 自动存档 | `GameFrame.autoSave` |

## 7. 和原来那版的区别

| | 原来那版 | 这一版 |
| --- | --- | --- |
| 文件数 | 29 个，分 5 个包 | 8 个，1 个包 |
| 棋子 | 7 个类 + 抽象父类 | 一个 `char[][]` 加 `switch` |
| 密码 | PBKDF2 加盐哈希 | 明文 |
| 存档 | SHA-256 校验和 + 局面合法性校验 | 纯文本，只做基本检查 |
| 界面控件 | 自定义圆角按钮、主题类 | 标准 `JButton`、`JOptionPane` |

旧版本还在 git 里，想对照着看可以：

```bash
git worktree add ../XiangQi-old 5226bd4
```

这会在旁边的 `XiangQi-old` 文件夹里恢复旧版本，不影响现在的代码。
