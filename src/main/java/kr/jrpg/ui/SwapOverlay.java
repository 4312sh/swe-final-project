package kr.jrpg.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Ellipse;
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
 *
 * 캐릭터 선택 화면처럼 파티 6칸을 3×2 카드로 보여 준다.
 * 고를 수 있는 카드는 대기 중인 생존 동료뿐이고, 나머지(출전 중·기절·교체 예정·빈 자리)는 흐리게 표시한다.
 * 조작: 방향키로 카드 이동, Enter 출전, (자발적 교체일 때) Esc 취소
 */
public class SwapOverlay extends Pane {
    private static final int COLS = 3;
    private static final double CARD_W = 236, CARD_H = 200;

    private final List<Enemy> enemies;
    private final Consumer<Hero> onChosen;
    private final List<Hero> blocked;   // 이번에는 고를 수 없는 대기 동료 (다른 영웅이 이미 교체 예정)
    private Runnable onCancel;

    /** 6칸 각각의 카드와 그 칸의 영웅 (빈 칸이면 null) */
    private final List<StackPane> cards = new ArrayList<>();
    private final List<Hero> slotHeroes = new ArrayList<>();
    private final List<Boolean> selectable = new ArrayList<>();
    private final Label matchup = Ui.label("", Ui.body(12), Ui.LAVENDER);
    private final Button confirm = Ui.primaryButton("", 300, 50);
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
        setStyle("-fx-background-color: rgba(13, 11, 38, 0.66);");

        Hero out = party.getActive(slot);
        StackPane win = Ui.window(816, 664, true);
        VBox box = new VBox(10);
        box.setPadding(new Insets(22, 28, 22, 28));
        box.getChildren().addAll(
                Ui.shadowed(voluntary ? "SWITCH" : "KNOCKED OUT", Ui.silk(14), Ui.PINK, 2),
                Ui.shadowed(voluntary ? Josa.eunNeun(out.getName()) + " 교체합니다" : Josa.iGa(out.getName()) + " 쓰러졌습니다",
                        Ui.title(32), Ui.TEXT, 3),
                Ui.label(voluntary
                                ? "대기 동료와 자리를 바꿉니다. 이번 행동은 교체로 쓰이고, 들어온 동료는 다음 라운드부터 행동합니다."
                                : "빈 자리에 출전할 동료를 고르세요. 다음 라운드부터 행동합니다.",
                        Ui.body(12), Ui.TEXT));

        // ── 3×2 카드 ──
        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(14);
        List<Hero> members = party.getMembers();
        for (int i = 0; i < Party.MAX_SIZE; i++) {
            Hero h = i < members.size() ? members.get(i) : null;
            String state = stateOf(party, h, out);
            boolean canPick = state == null;
            StackPane card = buildCard(h, state, i < Party.ACTIVE_SLOTS);
            int index = i;
            if (canPick) {
                card.setOnMouseEntered(e -> select(index));
                card.setOnMouseClicked(e -> {
                    select(index);
                    confirm();
                });
            }
            cards.add(card);
            slotHeroes.add(h);
            selectable.add(canPick);
            grid.add(card, i % COLS, i / COLS);
        }
        box.getChildren().add(grid);

        // ── 상성 미리보기 + 버튼 ──
        matchup.setWrapText(true);
        StackPane info = new StackPane(matchup);
        info.getStyleClass().add("panel");
        info.setAlignment(Pos.CENTER_LEFT);
        info.setPadding(new Insets(8, 12, 8, 12));
        info.setMinHeight(36);
        Label keys = Ui.label("방향키 이동 · Enter 출전" + (voluntary ? " · Esc 취소" : ""), Ui.body(11), Ui.LAVENDER);
        HBox bottom = new HBox(16, keys, new Pane(), confirm);
        HBox.setHgrow(bottom.getChildren().get(1), javafx.scene.layout.Priority.ALWAYS);
        bottom.setAlignment(Pos.CENTER_LEFT);
        box.getChildren().addAll(info, bottom);
        confirm.setOnAction(e -> confirm());
        win.getChildren().add(box);
        getChildren().add(Ui.at(win, (Screen.W - 816) / 2, (Screen.H - 664) / 2));

        for (int i = 0; i < selectable.size(); i++) {
            if (selectable.get(i)) {
                select(i);
                break;
            }
        }
    }

    /** 카드에 붙는 상태 문구. null 이면 고를 수 있는 카드 */
    private String stateOf(Party party, Hero h, Hero out) {
        if (h == null) return "빈 자리";
        if (h == out) return h.isFainted() ? "기절 · 교체됨" : "교체됨";
        if (party.isActive(h)) return h.isFainted() ? "기절" : "출전 중";
        if (h.isFainted()) return "기절 · 부활 아이템 필요";
        if (blocked.contains(h)) return "다른 영웅이 교체 예정";
        return null;
    }

    private StackPane buildCard(Hero h, String state, boolean activeSlot) {
        StackPane card = new StackPane();
        card.getStyleClass().add("card");
        card.setPrefSize(CARD_W, CARD_H);
        card.setMinSize(CARD_W, CARD_H);
        if (h == null) {
            card.getStyleClass().setAll("panel-dashed");
            Label empty = Ui.label("빈 자리", Ui.title(20), Ui.MUTED);
            card.getChildren().add(empty);
            card.setOpacity(0.6);
            return card;
        }

        Pane content = new Pane();
        // 스프라이트 칸 (교체 창에서는 오른쪽을 보는 전투 방향으로)
        Pane stage = new Pane();
        stage.getStyleClass().add("panel");
        stage.setPrefSize(CARD_W - 28, 86);
        Ellipse shadow = new Ellipse((CARD_W - 28) / 2, 76, 40, 7);
        shadow.setFill(Color.web("#3A5B6E"));
        shadow.setOpacity(0.8);
        ImageView sprite = Ui.sprite(h.getSpriteKey(), 0.92, true);
        sprite.relocate((CARD_W - 28) / 2 - sprite.getFitWidth() / 2, 80 - sprite.getFitHeight());
        stage.getChildren().addAll(shadow, sprite);
        Label slotTag = Ui.tag(activeSlot ? "FRONT" : "BENCH", activeSlot ? Ui.MINT : Ui.LAVENDER, Ui.DARK, Ui.silk(9));
        stage.getChildren().add(Ui.at(slotTag, 6, 6));
        stage.getChildren().add(Ui.at(Ui.elementChip(h.getDefElement()), CARD_W - 28 - 32, 6));
        content.getChildren().add(Ui.at(stage, 14, 14));

        HBox name = new HBox(6, Ui.shadowed(h.getName(), Ui.title(22), Ui.TEXT, 2), Ui.label(h.getHeroClass().getRole(), Ui.body(11), Ui.LAVENDER));
        name.setAlignment(Pos.BASELINE_LEFT);
        content.getChildren().add(Ui.at(name, 14, 104));

        content.getChildren().add(Ui.at(bar("HP", Ui.PINK, Ui.HP, h.getHp(), h.getMaxHp()), 14, 136));
        content.getChildren().add(Ui.at(bar("MP", Ui.MP, Ui.MP, h.getMp(), h.getMaxMp()), 14, 154));

        String info = state != null ? state
                : "물공 " + h.getStats().getAtk() + " · 마공 " + h.getStats().getMatk() + " · 속도 " + h.getSpeed();
        Label infoLabel = Ui.label(info, Ui.bodyBold(11), state != null ? Ui.PINK : Ui.LAVENDER);
        content.getChildren().add(Ui.at(infoLabel, 14, 174));

        card.getChildren().add(content);
        if (state != null) {
            card.setOpacity(0.5);
            card.setStyle("-fx-cursor: default;");
        }
        return card;
    }

    private static HBox bar(String label, Color labelColor, Color fill, int value, int max) {
        Gauge g = new Gauge(112, 10, fill);
        g.set(value, max, false);
        Label l = Ui.label(label, Ui.silk(10), labelColor);
        l.setMinWidth(22);
        Label n = Ui.label(value + "/" + max, Ui.pixel(9), Ui.TEXT);
        HBox row = new HBox(6, l, g, n);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private void select(int index) {
        if (index < 0 || !selectable.get(index)) return;
        if (selected >= 0) cards.get(selected).getStyleClass().remove("picked");
        selected = index;
        cards.get(index).getStyleClass().add("picked");
        Hero h = slotHeroes.get(index);
        confirm.setGraphic(Ui.label(h.getName() + " 출전  ▶", Ui.title(22), Ui.DARK));

        // 남은 적과의 상성 미리보기 (고유 스킬 기준)
        Skill s = h.getSkills().get(0);
        Element el = s.getElement() != null ? s.getElement() : h.getDefElement();
        StringBuilder sb = new StringBuilder(h.getName() + "의 " + (s.getElement() != null ? s.getName() : "기본 공격")
                + "(" + el.getLabel() + ")  →  ");
        for (int i = 0; i < enemies.size(); i++) {
            Enemy e = enemies.get(i);
            if (i > 0) sb.append("  ·  ");
            sb.append(e.getName()).append("(").append(e.getDefElement().getLabel()).append(") ")
                    .append(Element.describe(el.against(e.getDefElement())));
        }
        matchup.setText(sb.toString());
    }

    private void confirm() {
        if (selected >= 0) onChosen.accept(slotHeroes.get(selected));
    }

    /** Esc 를 눌렀을 때 할 일 (자발적 교체에서만 설정). 설정하지 않으면 Esc 는 무시된다 */
    public void setOnCancel(Runnable onCancel) {
        this.onCancel = onCancel;
    }

    /** dir 방향(±1 = 좌우, ±3 = 위아래)으로 다음 고를 수 있는 카드 */
    private void moveSelection(int step) {
        int n = selectable.size();
        int i = selected;
        for (int tries = 0; tries < n; tries++) {
            i = ((i + step) % n + n) % n;
            if (selectable.get(i)) {
                select(i);
                return;
            }
            if (Math.abs(step) == COLS) step = step > 0 ? 1 : -1;   // 위아래 칸이 막혀 있으면 가까운 칸으로
        }
    }

    public void onKey(KeyEvent e) {
        if (e.getCode() == KeyCode.ESCAPE && onCancel != null) {
            onCancel.run();
            return;
        }
        if (selected < 0) return;
        switch (e.getCode()) {
            case LEFT: moveSelection(-1); break;
            case RIGHT: moveSelection(1); break;
            case UP: moveSelection(-COLS); break;
            case DOWN: moveSelection(COLS); break;
            case ENTER: case SPACE: confirm(); break;
            default: break;
        }
    }
}
