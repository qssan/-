# 中国象棋 Xiangqi

CS109《计算机程序设计基础》课程项目：使用 **Java + Swing** 实现完整中国象棋，包含图形界面、完整对局规则、多用户登录、存读档，以及三项高级功能。

![主界面](docs/screenshot-game.png)

## 1. 功能完成情况

### 基础任务（80 分）

| 任务 | 分值 | 实现情况 |
| --- | --- | --- |
| 1. 游戏初始化 | 10 | 绘制河界、九宫、全部初始棋子；`新游戏 / Ctrl+N` 随时重开；界面始终显示当前行棋方 |
| 2. 多用户登录 | 15 | 登录、注册、游客三种入口；用户名唯一；账号写入本地文件，重启程序后仍可登录；游客不能存读档 |
| 3. 游戏存读档 | 15 | 每个注册用户 3 个手动存档位 + 1 个自动存档位；保存棋盘、行棋方、状态与完整棋谱；SHA-256 校验和 + 局面合法性校验，损坏/被修改的存档会被拒绝且不会崩溃；用户只能读取自己的存档 |
| 4. 对局逻辑 | 30 | 七类棋子全部走法；吃子；将军、将死、困毙；认输、协议和棋；将军/胜负/和棋提示；高亮上一步并显示中文记谱 |
| 5. 图形用户界面 | 10 | 纯 Swing 图形界面，点击落子，无需命令行；状态、回合、棋谱集中显示 |
| 6. 高级功能 | 30/20 | 见下节，完成了 **3 项** |

### 高级功能（选择 3 项）

1. **合法落点高亮**：选中棋子后，棋盘上用绿点标出所有合法落点，可吃子的位置用绿色圆环标出（走法由 `Board.legalTargets` 计算，已过滤“走后被将军”的非法走法）。
2. **悔棋**：按钮 / 菜单 / `Ctrl+Z` 撤销上一步，恢复被吃棋子与行棋方；被将死或认输后也可以悔棋继续对局。
3. **自动存档**：注册用户每落一子都会自动保存到“自动存档”槽位；重新登录时若检测到自动存档，会询问是否继续上一局。

## 2. 运行方式

环境要求：**JDK 17 或更高**（课程环境为 JDK 25），Maven 可选。

### 方式一：IntelliJ IDEA（推荐）

1. `File → Open`，选择本文件夹（包含 `pom.xml`），以 Maven 工程加载。
2. 打开 `src/main/java/edu/sustech/xiangqi/Main.java`，运行 `main` 方法。
3. 在登录窗口选择 **注册** 创建账号，或点击 **以游客身份试玩**。

### 方式二：Maven 命令行

```bash
mvn clean package
java -jar target/xiangqi-1.0.0.jar
```

### 方式三：只用 JDK（不需要 Maven）

```bash
# Windows
run.bat
# macOS / Linux
./run.sh
```

脚本会把源码编译到 `build/classes` 并启动程序。

## 3. 操作说明

| 操作 | 说明 |
| --- | --- |
| 左键点击棋子 | 选中棋子，显示其合法落点 |
| 左键点击落点 | 落子；点击另一枚己方棋子则切换选择 |
| 右键 | 取消选择 |
| `Ctrl + N` | 新游戏（对局未结束时先确认） |
| `Ctrl + Z` | 悔棋 |
| `Ctrl + S` / `Ctrl + O` | 保存 / 读取存档 |
| 菜单「对局」 | 新游戏、悔棋、求和、认输、退出登录 |
| 菜单「存档」 | 保存对局、读取对局 |
| 菜单「帮助」 | 规则说明、关于 |

## 4. 数据文件

所有数据保存在用户目录下的 `.xiangqi` 文件夹（可通过 `-Dxiangqi.home=路径` 修改）：

```
~/.xiangqi/
├── users.txt                  # 账号：用户名 | 盐 | PBKDF2 哈希
└── saves/
    └── <用户名>/
        ├── slot0.sav          # 自动存档
        ├── slot1.sav
        ├── slot2.sav
        └── slot3.sav
```

密码使用 **PBKDF2-HMAC-SHA256（12 万次迭代 + 随机盐）** 保存，文件中没有明文密码。

### 存档格式与容错

存档为 UTF-8 文本，最后一行是所有内容的 SHA-256 校验和：

```
XIANGQI-SAVE 1
user=alice
slot=1
turn=RED
status=IN_PROGRESS
message=
board=rnbakabnr/9/1c5c1/p1p1p1p1p/9/9/P1P1P1P1P/1C5C1/9/RNBAKABNR
moves=0
m=7,1,7,4,-,1,红 炮二平五
checksum=...
```

读取时会依次检查：文件大小 → 校验和 → 版本 → 用户名与槽位 → 行棋方 → 对局状态 → 棋盘（10 行 × 9 列、将帅数量、士/象/兵位置）→ 棋谱合法性。任何一步失败都会抛出带中文说明的 `SaveException`，界面只提示错误，不会崩溃。

## 5. 项目结构

```
src/main/java/edu/sustech/xiangqi/
├── Main.java                     # 程序入口：登录 → 棋盘
├── model/
│   ├── Board.java                # 棋盘、回合、将军/将死/困毙、悔棋
│   ├── Piece.java                # 棋子抽象类
│   ├── GeneralPiece.java         # 帅/将
│   ├── AdvisorPiece.java         # 仕/士
│   ├── ElephantPiece.java        # 相/象
│   ├── HorsePiece.java           # 马
│   ├── RookPiece.java            # 车
│   ├── CannonPiece.java          # 炮
│   ├── SoldierPiece.java         # 兵/卒
│   ├── PieceType.java            # 棋子种类、名称与存档编码
│   ├── Move.java / MoveNotation.java  # 棋谱记录与中文记谱
│   ├── GameStatus.java           # 对局状态
│   └── PlayerSession.java        # 当前玩家（注册用户 / 游客）
├── controller/
│   └── ChessController.java      # 鼠标交互与选中状态
├── view/
│   ├── ChessFrame.java           # 主窗口、菜单、存读档与胜负提示
│   ├── BoardPanel.java           # 棋盘与棋子绘制、高亮与落点提示
│   ├── SidePanel.java            # 玩家、状态、按钮、棋谱
│   ├── LoginDialog.java          # 登录 / 注册 / 游客
│   ├── SaveSlotDialog.java       # 存档槽选择
│   ├── RoundButton.java          # 圆角按钮
│   └── Theme.java                # 配色与字体
├── auth/
│   ├── UserStore.java            # 账号存储与密码哈希
│   └── AuthException.java
└── persist/
    ├── SaveManager.java          # 存档读写、校验、损坏检测
    ├── SaveInfo.java
    └── SaveException.java

src/test/java/edu/sustech/xiangqi/SelfCheck.java   # 124 项无界面自检
```

## 6. 自检

`SelfCheck` 覆盖七类棋子走法、回合、吃子、将军、将死、困毙、悔棋、中文记谱、鼠标操作流程、存读档、损坏/篡改存档检测以及账号注册登录：

```bash
# 先编译主程序
mvn -q compile
# 编译并运行自检
javac -encoding UTF-8 -cp target/classes -d target/test-classes \
      src/test/java/edu/sustech/xiangqi/SelfCheck.java
java -cp "target/classes;target/test-classes" edu.sustech.xiangqi.SelfCheck
```

Windows 下也可以直接运行 `run-tests.bat`。全部通过时输出：

```
passed=124 failed=0
```

## 7. 界面截图

| 登录 | 对局 |
| --- | --- |
| ![登录](docs/screenshot-login.png) | ![对局](docs/screenshot-game.png) |
