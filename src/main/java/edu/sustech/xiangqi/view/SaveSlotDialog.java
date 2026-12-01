package edu.sustech.xiangqi.view;

import edu.sustech.xiangqi.persist.SaveInfo;
import edu.sustech.xiangqi.persist.SaveManager;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Window;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 选择存档槽位的对话框（保存 / 读取共用）。 */
final class SaveSlotDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    enum Mode { SAVE, LOAD }

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    private final Mode mode;
    private final Map<Integer, SaveInfo> existing;
    private final ButtonGroup group = new ButtonGroup();
    private Integer selected;

    private SaveSlotDialog(Window owner, Mode mode, String user, SaveManager manager) {
        super(owner, mode == Mode.SAVE ? "保存对局" : "读取对局", ModalityType.APPLICATION_MODAL);
        this.mode = mode;
        this.existing = new HashMap<>();
        for (SaveInfo info : manager.list(user)) {
            existing.put(info.slot(), info);
        }

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Theme.PANEL_BG);
        root.setBorder(BorderFactory.createEmptyBorder(18, 20, 16, 20));

        JLabel title = new JLabel(mode == Mode.SAVE ? "选择保存位置" : "选择要读取的存档");
        title.setFont(Theme.font(Font.BOLD, 16));
        title.setForeground(Theme.TEXT);

        JLabel subtitle = new JLabel("账号：" + user + (mode == Mode.SAVE
                ? " · 新存档会覆盖同一槽位的旧记录" : " · 只能读取自己的存档"));
        subtitle.setFont(Theme.font(Font.PLAIN, 11));
        subtitle.setForeground(Theme.TEXT_MUTED);

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.add(title);
        header.add(Box.createVerticalStrut(4));
        header.add(subtitle);

        JPanel list = new JPanel();
        list.setOpaque(false);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));

        List<Integer> slots = new ArrayList<>();
        if (mode == Mode.SAVE) {
            for (int slot = SaveManager.MIN_MANUAL_SLOT; slot <= SaveManager.MAX_SLOT; slot++) {
                slots.add(slot);
            }
        } else {
            slots.addAll(existing.keySet());
            slots.sort(Integer::compareTo);
        }

        if (slots.isEmpty()) {
            JLabel empty = new JLabel("当前账号还没有任何存档。");
            empty.setForeground(Theme.TEXT_MUTED);
            empty.setFont(Theme.font(Font.PLAIN, 13));
            list.add(empty);
        }

        int index = 0;
        for (int slot : slots) {
            SaveInfo info = existing.get(slot);
            JRadioButton radio = new JRadioButton(slotName(slot));
            radio.setOpaque(false);
            radio.setForeground(Theme.TEXT);
            radio.setFont(Theme.font(Font.BOLD, 13));
            radio.setEnabled(mode == Mode.SAVE || info == null || info.valid());

            JLabel detail = new JLabel(describe(info));
            detail.setForeground(info != null && !info.valid() ? new Color(0xE06B5A) : Theme.TEXT_MUTED);
            detail.setFont(Theme.font(Font.PLAIN, 11));

            JPanel row = new JPanel();
            row.setOpaque(false);
            row.setLayout(new BoxLayout(row, BoxLayout.Y_AXIS));
            row.setBorder(BorderFactory.createEmptyBorder(8, 2, 8, 2));
            radio.setAlignmentX(Component.LEFT_ALIGNMENT);
            detail.setAlignmentX(Component.LEFT_ALIGNMENT);
            row.add(radio);
            row.add(detail);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));

            group.add(radio);
            radio.addActionListener(e -> selected = slot);
            list.add(row);
            if (index == 0 && radio.isEnabled()) {
                radio.setSelected(true);
                selected = slot;
            }
            index++;
        }

        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.CARD_BORDER, 1, true));
        scroll.getViewport().setBackground(Theme.CARD_BG);
        scroll.setOpaque(false);

        RoundButton cancel = new RoundButton("取消");
        RoundButton ok = new RoundButton(mode == Mode.SAVE ? "保存" : "读取", true);
        cancel.addActionListener(e -> dispose());
        ok.addActionListener(e -> confirm());

        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        buttons.setLayout(new BoxLayout(buttons, BoxLayout.X_AXIS));
        buttons.add(Box.createHorizontalGlue());
        cancel.setPreferredSize(new Dimension(96, 34));
        cancel.setMaximumSize(new Dimension(96, 34));
        ok.setPreferredSize(new Dimension(110, 34));
        ok.setMaximumSize(new Dimension(110, 34));
        buttons.add(cancel);
        buttons.add(Box.createHorizontalStrut(10));
        buttons.add(ok);

        root.add(header, BorderLayout.NORTH);
        root.add(scroll, BorderLayout.CENTER);
        root.add(buttons, BorderLayout.SOUTH);

        setContentPane(root);
        setSize(440, 330);
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    static Integer pick(Component parent, Mode mode, String user, SaveManager manager) {
        Window owner = parent instanceof Window
                ? (Window) parent
                : javax.swing.SwingUtilities.getWindowAncestor(parent);
        SaveSlotDialog dialog = new SaveSlotDialog(owner, mode, user, manager);
        dialog.setVisible(true);
        return dialog.selected;
    }

    private void confirm() {
        if (selected == null) {
            return;
        }
        if (mode == Mode.SAVE && existing.containsKey(selected)) {
            int choice = javax.swing.JOptionPane.showConfirmDialog(this,
                    "存档位 " + selected + " 已有存档，确定覆盖吗？",
                    "覆盖存档", javax.swing.JOptionPane.YES_NO_OPTION,
                    javax.swing.JOptionPane.WARNING_MESSAGE);
            if (choice != javax.swing.JOptionPane.YES_OPTION) {
                return;
            }
        }
        dispose();
    }

    private static String slotName(int slot) {
        return slot == SaveManager.AUTO_SLOT ? "自动存档" : "存档位 " + slot;
    }

    private static String describe(SaveInfo info) {
        if (info == null) {
            return "空槽位";
        }
        if (!info.valid()) {
            return "存档损坏：" + info.error();
        }
        return info.statusText() + " · " + info.moves() + " 步 · " + TIME_FORMAT.format(info.time());
    }
}
