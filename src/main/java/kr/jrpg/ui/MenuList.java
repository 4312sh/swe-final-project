package kr.jrpg.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * 키보드(↑↓ Enter)와 마우스로 고르는 세로 메뉴.
 * 선택 줄은 보라 배경 + 분홍 '>' 커서.
 */
public class MenuList extends VBox {
    private final List<HBox> rows = new ArrayList<>();
    private final List<Boolean> enabled = new ArrayList<>();
    private final List<Label> cursors = new ArrayList<>();
    private final Font font;
    private final double rowHeight;
    private int selected = -1;
    private IntConsumer onActivate = i -> {};
    private IntConsumer onSelect = i -> {};

    public MenuList(Font font, double rowHeight) {
        this.font = font;
        this.rowHeight = rowHeight;
        setSpacing(4);
    }

    public MenuList addItem(String text, String meta, boolean isEnabled) {
        int index = rows.size();
        Label cursor = Ui.label(">", Ui.silk(14), Ui.PINK);
        cursor.setMinWidth(18);
        cursor.setVisible(false);
        Label main = Ui.shadowed(text, font, Ui.TEXT, 2);
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        HBox row = new HBox(6, cursor, main, gap);
        if (meta != null) row.getChildren().add(Ui.label(meta, Ui.body(11), Ui.LAVENDER));
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(0, 10, 0, 8));
        row.setMinHeight(rowHeight);
        row.setPrefHeight(rowHeight);
        row.getStyleClass().add("menu-row");
        if (!isEnabled) row.getStyleClass().add("disabled");

        row.setOnMouseEntered(e -> { if (isEnabled) select(index); });
        row.setOnMouseClicked(e -> {
            if (!isEnabled) return;
            select(index);
            onActivate.accept(index);
        });

        rows.add(row);
        enabled.add(isEnabled);
        cursors.add(cursor);
        getChildren().add(row);
        if (selected < 0 && isEnabled) select(index);
        return this;
    }

    public void select(int index) {
        if (index < 0 || index >= rows.size()) return;
        if (selected >= 0) {
            rows.get(selected).getStyleClass().remove("selected");
            cursors.get(selected).setVisible(false);
        }
        selected = index;
        rows.get(index).getStyleClass().add("selected");
        cursors.get(index).setVisible(true);
        onSelect.accept(index);
    }

    /** 위(-1)/아래(+1)로 이동. 비활성 줄은 건너뛴다 */
    public void move(int delta) {
        if (rows.isEmpty()) return;
        int i = selected;
        for (int step = 0; step < rows.size(); step++) {
            i = (i + delta + rows.size()) % rows.size();
            if (enabled.get(i)) {
                select(i);
                return;
            }
        }
    }

    public void activate() {
        if (selected >= 0 && enabled.get(selected)) onActivate.accept(selected);
    }

    public int getSelected() {
        return selected;
    }

    public void setOnActivate(IntConsumer handler) {
        this.onActivate = handler;
    }

    public void setOnSelect(IntConsumer handler) {
        this.onSelect = handler;
    }

    /** 줄 글자색 바꾸기 (비활성 표시 등) */
    public void setRowColor(int index, Color color) {
        ((Label) rows.get(index).getChildren().get(1)).setTextFill(color);
    }
}
