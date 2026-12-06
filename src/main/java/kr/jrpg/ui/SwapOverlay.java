package kr.jrpg.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import kr.jrpg.skill.Skill;
import kr.jrpg.type.Element;
import kr.jrpg.unit.Enemy;
import kr.jrpg.unit.Hero;
import kr.jrpg.unit.Party;
import kr.jrpg.util.Josa;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * W4 교체 모달: 출전 자리에 내보낼 대기 동료 고르기.
 *  - 기본: 출전 영웅이 쓰러졌을 때 (라운드 끝)
 *  - voluntary: 살아 있는 출전 영웅이 직접 교체를 고른 경우 (전투 메뉴의 '교체'). Esc 로 취소 가능
 */
public class SwapOverlay extends Pane {
    private final List<Hero> choices = new ArrayList<>();
    private final List<HBox> rows = new ArrayList<>();
    private final List<Enemy> enemies;
    private final Consumer<Hero> onChosen;
    private final List<Hero> blocked;   // 이번에는 고를 수 없는 대기 동료 (다른 영웅이 이미 교체 예정)
    private Runnable onCancel;
    private final Label matchup = Ui.label("", Ui.body(12), Ui.LAVENDER);
    private final Button confirm = Ui.primaryButton("", 528, 50);
    private int selected = -1;

    /** 쓰러진 영웅의 자리 교체 (기존 동작 그대로) */
    public SwapOverlay(Party party, int slot, List<Enemy> enemies, Consumer<Hero> onChosen) {
        this(party, slot, enemies, onChosen, false, List.of());
    }

    public SwapOverlay(Party party, int slot, List<Enemy> enemies, Consumer<Hero> onChosen,
                       boolean voluntary, List<Hero> blocked) {
        this.enemies = enemies;
        this.onChosen = onChosen;
        this.blocked = blocked;
        setPrefSize(Screen.W, Screen.H);
        setStyle("-fx-background-color: rgba(13, 11, 38, 0.62);");

        Hero out = party.getActive(slot);
        StackPane win = Ui.window(580, 262 + party.getBench().size() * 62, true);
        VBox box = new VBox(12);
        box.setPadding(new Insets(24, 26, 22, 26));
        box.getChildren().addAll(
                Ui.shadowed(voluntary ? "SWITCH" : "KNOCKED OUT", Ui.silk(14), Ui.PINK, 2),
                Ui.shadowed(voluntary ? Josa.eunNeun(out.getName()) + " 교체합니다" : Josa.iGa(out.getName()) + " 쓰러졌습니다",
                        Ui.title(34), Ui.TEXT, 3),
                Ui.label(voluntary
                                ? "대기 동료와 자리를 바꿉니다. 이번 행동은 교체로 쓰이고, 들어온 동료는 다음 라운드부터 행동합니다. (Esc 취소)"
                                : "빈 자리에 출전할 동료를 고르세요. 다음 라운드부터 행동합니다.",
                        Ui.body(12), Ui.TEXT));

        VBox list = new VBox(10);
        for (Hero h : party.getBench()) {
            HBox row = row(h);
            list.getChildren().add(row);
            if (!h.isFainted() && !blocked.contains(h)) {
                int index = choices.size();
                choices.add(h);
                rows.add(row);
                row.setOnMouseEntered(e -> select(index));
                row.setOnMouseClicked(e -> {
                    select(index);
                    confirm();
                });
            }
        }
        box.getChildren().add(list);

        matchup.setWrapText(true);
        StackPane info = new StackPane(matchup);
        info.getStyleClass().add("panel");
        info.setAlignment(Pos.CENTER_LEFT);
        info.setPadding(new Insets(8, 12, 8, 12));
        Region grow = new Region();
        VBox.setVgrow(grow, Priority.ALWAYS);
        box.getChildren().addAll(info, grow, confirm);
        confirm.setOnAction(e -> confirm());
        win.getChildren().add(box);
        getChildren().add(Ui.at(win, 350, Math.max(96, (Screen.H - win.getPrefHeight()) / 2 - 20)));

        if (!choices.isEmpty()) select(0);
    }

    private HBox row(Hero h) {
        Label cursor = Ui.label(">", Ui.silk(14), Ui.PINK);
        cursor.setVisible(false);
        cursor.setMinWidth(14);
        Region grow = new Region();
        HBox.setHgrow(grow, Priority.ALWAYS);
        boolean unavailable = h.isFainted() || blocked.contains(h);
        String right = h.isFainted() ? "기절 · 부활 아이템 필요"
                : blocked.contains(h) ? "다른 영웅이 교체 예정"
                : "HP " + h.getHp() + "/" + h.getMaxHp() + " · 속도 " + h.getSpeed() + " · " + h.getHeroClass().getRole();
        HBox row = new HBox(10, cursor, Ui.shadowed(h.getName(), Ui.title(24), unavailable ? Ui.MUTED : Ui.TEXT, 2),
                Ui.elementChip(h.getDefElement()), grow, Ui.label(right, Ui.bodyBold(12), unavailable ? Ui.MUTED : Ui.TEXT));
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(0, 16, 0, 12));
        row.setPrefHeight(52);
        if (unavailable) {
            row.getStyleClass().add("panel-dashed");
            row.setOpacity(0.7);
        } else {
            row.setStyle(style(false));
        }
        return row;
    }

    private static String style(boolean on) {
        return on ? "-fx-background-color: #6C63D9; -fx-border-color: #FFFFFF; -fx-border-width: 2; -fx-cursor: hand;"
                : "-fx-background-color: #1B1946; -fx-border-color: #C9CCFF; -fx-border-width: 2; -fx-cursor: hand;";
    }

    private void select(int index) {
        if (selected >= 0) {
            rows.get(selected).setStyle(style(false));
            rows.get(selected).getChildren().get(0).setVisible(false);
        }
        selected = index;
        rows.get(index).setStyle(style(true));
        rows.get(index).getChildren().get(0).setVisible(true);
        Hero h = choices.get(index);
        confirm.setGraphic(Ui.label(h.getName() + " 출전  ▶", Ui.title(22), Ui.DARK));

        // 남은 적과의 상성 미리보기 (고유 스킬 기준)
        Skill s = h.getSkills().get(0);
        Element el = s.getElement() != null ? s.getElement() : h.getDefElement();
        StringBuilder sb = new StringBuilder(h.getName() + "의 " + (s.getElement() != null ? s.getName() : "기본 공격") + "(" + el.getLabel() + ")  →  ");
        for (int i = 0; i < enemies.size(); i++) {
            Enemy e = enemies.get(i);
            if (i > 0) sb.append("  ·  ");
            sb.append(e.getName()).append("(").append(e.getDefElement().getLabel()).append(") ").append(Element.describe(el.against(e.getDefElement())));
        }
        matchup.setText(sb.toString());
    }

    private void confirm() {
        if (selected >= 0) onChosen.accept(choices.get(selected));
    }

    /** Esc 를 눌렀을 때 할 일 (자발적 교체에서만 설정). 설정하지 않으면 Esc 는 무시된다 */
    public void setOnCancel(Runnable onCancel) {
        this.onCancel = onCancel;
    }

    public void onKey(KeyEvent e) {
        if (e.getCode() == KeyCode.ESCAPE && onCancel != null) {
            onCancel.run();
            return;
        }
        if (choices.isEmpty()) return;
        if (e.getCode() == KeyCode.UP) select((selected + choices.size() - 1) % choices.size());
        else if (e.getCode() == KeyCode.DOWN) select((selected + 1) % choices.size());
        else if (e.getCode() == KeyCode.ENTER || e.getCode() == KeyCode.SPACE) confirm();
    }
}
