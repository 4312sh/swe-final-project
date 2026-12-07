package kr.jrpg.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Ellipse;
import kr.jrpg.game.Game;
import kr.jrpg.unit.Hero;
import kr.jrpg.unit.HeroClass;
import kr.jrpg.unit.Stats;

import java.util.ArrayList;
import java.util.List;

/** W2 캐릭터 선택: 6직업 중 3명 + 스킨 A/B. 고른 순서대로 출전1 · 출전2 · 대기 */
public class SelectScreen extends Screen {
    private static final double CARD_W = 282, CARD_H = 288;

    private final HeroClass[] classes = HeroClass.values();
    private final int[] skins = new int[classes.length];
    private final List<Integer> picked = new ArrayList<>();
    private final StackPane[] cards = new StackPane[classes.length];
    private final Label partyCount = Ui.shadowed("2/3", Ui.pixel(18), Ui.TEXT, 2);
    private final VBox partySlots = new VBox(10);
    private final Button start = Ui.primaryButton("모험 시작  ▶", 276, 56);
    private int focus = 0;

    public SelectScreen(App app) {
        super(app);
        addBackground(0.6);

        // ── 상단 바 ──
        StackPane header = Ui.window(1232, 58);
        Label back = Ui.label("<", Ui.silk(18), Ui.PINK);
        back.setOnMouseClicked(e -> app.show(new TitleScreen(app)));
        back.setStyle("-fx-cursor: hand;");
        Label title = Ui.shadowed("함께 떠날 동료 3명을 고르세요", Ui.title(28), Ui.TEXT, 2);
        Label sub = Ui.label("직군마다 스킨 A/B를 고를 수 있어요 · 방향키 이동, Enter 선택, A/B 스킨", Ui.body(12), Ui.LAVENDER);
        Region grow = new Region();
        HBox.setHgrow(grow, Priority.ALWAYS);
        HBox bar = new HBox(14, back, title, sub, grow, Ui.shadowed("PARTY", Ui.silk(14), Ui.MINT, 2), partyCount);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(0, 26, 0, 24));
        header.getChildren().add(bar);
        getChildren().add(Ui.at(header, 24, 20));

        // ── 카드 6장 ──
        for (int i = 0; i < classes.length; i++) {
            cards[i] = buildCard(i);
            getChildren().add(Ui.at(cards[i], 24 + (i % 3) * 300, 100 + (i / 3) * 306));
        }

        // ── 내 파티 패널 ──
        StackPane panel = Ui.window(316, 596);
        VBox box = new VBox(10);
        box.setPadding(new Insets(22, 22, 22, 22));
        box.getChildren().addAll(Ui.shadowed("내 파티", Ui.title(26), Ui.TEXT, 2), partySlots);
        Label info = Ui.label("스킨은 외형만 바뀌고 능력치·스킬은 같아요. 카드를 다시 누르면 선택 해제", Ui.body(12), Ui.LAVENDER);
        info.setWrapText(true);
        StackPane infoBox = new StackPane(info);
        infoBox.getStyleClass().add("panel");
        infoBox.setPadding(new Insets(10, 12, 10, 12));
        Region grow2 = new Region();
        VBox.setVgrow(grow2, Priority.ALWAYS);
        box.getChildren().addAll(infoBox, grow2, start);
        panel.getChildren().add(box);
        getChildren().add(Ui.at(panel, 940, 100));

        start.setOnAction(e -> begin());
        refresh();
    }

    private StackPane buildCard(int index) {
        StackPane card = new StackPane();
        card.getStyleClass().add("card");
        card.setPrefSize(CARD_W, CARD_H);
        card.setOnMouseClicked(e -> {
            focus = index;
            toggle(index);
        });
        card.setOnMouseEntered(e -> setFocus(index));
        return card;
    }

    /** 카드 내용을 현재 상태(스킨·선택 순서)로 다시 그린다 */
    private void fillCard(int index) {
        HeroClass c = classes[index];
        StackPane card = cards[index];
        Pane content = new Pane();

        // 스프라이트 칸
        Pane stage = new Pane();
        stage.getStyleClass().add("panel");
        stage.setPrefSize(250, 132);
        Ellipse shadow = new Ellipse(125, 112, 62, 12);
        shadow.setFill(Color.web("#3A5B6E"));
        shadow.setOpacity(0.8);
        ImageView sprite = Ui.sprite(spriteKey(index), 1.3, false);
        sprite.relocate(125 - sprite.getFitWidth() / 2, 118 - sprite.getFitHeight());
        stage.getChildren().addAll(shadow, sprite);
        int order = picked.indexOf(index);
        if (order >= 0) {
            stage.getChildren().add(Ui.at(Ui.tag(order < 2 ? "출전 " + (order + 1) : "대기", Ui.PINK, Ui.DARK, Ui.bodyBold(11)), 8, 8));
        }
        Label chip = Ui.elementChip(c.getElement());
        stage.getChildren().add(Ui.at(chip, 214, 8));
        content.getChildren().add(Ui.at(stage, 16, 16));

        // 이름 + 역할
        HBox name = new HBox(8, Ui.shadowed(c.getLabel(), Ui.title(28), Ui.TEXT, 2), Ui.label(c.getRole(), Ui.body(12), Ui.LAVENDER));
        name.setAlignment(Pos.BASELINE_LEFT);
        content.getChildren().add(Ui.at(name, 16, 154));

        // 스킨 A/B
        HBox skinRow = new HBox(8);
        skinRow.setAlignment(Pos.CENTER_LEFT);
        skinRow.getChildren().add(Ui.label("SKIN", Ui.silk(10), Ui.MINT));
        for (int s = 0; s < 2; s++) {
            int skin = s;
            Label chipLabel = Ui.label((s == 0 ? "A  " : "B  ") + c.getSkinName(s), Ui.bodyBold(12), skins[index] == s ? Ui.DARK : Ui.TEXT);
            chipLabel.getStyleClass().add("skin-chip");
            if (skins[index] == s) chipLabel.getStyleClass().add("on");
            chipLabel.setOnMouseClicked(e -> {
                e.consume();
                skins[index] = skin;
                refresh();
            });
            skinRow.getChildren().add(chipLabel);
        }
        content.getChildren().add(Ui.at(skinRow, 16, 196));

        // 스탯 줄
        Stats st = c.newStats();
        Label stats = Ui.label(String.format("HP %d   MP %d   물공 %d   마공 %d   속도 %d",
                st.getMaxHp(), st.getMaxMp(), st.getAtk(), st.getMatk(), st.getSpeed()), Ui.body(11), Ui.LAVENDER);
        StackPane statBar = new StackPane(stats);
        statBar.getStyleClass().add("panel");
        statBar.setAlignment(Pos.CENTER_LEFT);
        statBar.setPadding(new Insets(0, 10, 0, 10));
        statBar.setPrefSize(250, 26);
        content.getChildren().add(Ui.at(statBar, 16, 238));

        card.getChildren().setAll(content);
        card.getStyleClass().removeAll("picked", "focus");
        if (order >= 0) card.getStyleClass().add("picked");
        if (index == focus) card.getStyleClass().add("focus");
    }

    private String spriteKey(int index) {
        return classes[index].getSpriteKey() + (skins[index] == 0 ? "_a" : "_b");
    }

    private void toggle(int index) {
        Integer boxed = index;
        if (picked.contains(boxed)) picked.remove(boxed);
        else if (picked.size() < Game.STARTING_PICKS) picked.add(index);
        refresh();
    }

    private void setFocus(int index) {
        focus = index;
        for (int i = 0; i < cards.length; i++) {
            cards[i].getStyleClass().remove("focus");
            if (i == focus) cards[i].getStyleClass().add("focus");
        }
    }

    private void refresh() {
        for (int i = 0; i < classes.length; i++) fillCard(i);
        partyCount.setText(picked.size() + "/3");

        partySlots.getChildren().clear();
        partySlots.getChildren().add(Ui.label("FRONT", Ui.silk(12), Ui.MINT));
        for (int slot = 0; slot < 3; slot++) {
            if (slot == 2) partySlots.getChildren().add(Ui.label("BENCH", Ui.silk(12), Ui.MINT));
            partySlots.getChildren().add(slotRow(slot));
        }
        start.setDisable(picked.size() < Game.STARTING_PICKS);
    }

    private Pane slotRow(int slot) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(0, 12, 0, 12));
        row.setPrefSize(276, 64);
        row.getChildren().add(Ui.shadowed(String.valueOf(slot + 1), Ui.pixel(14), Ui.PINK, 2));
        if (slot < picked.size()) {
            int idx = picked.get(slot);
            HeroClass c = classes[idx];
            ImageView mini = Ui.sprite(spriteKey(idx), 0.62, false);
            StackPane miniBox = new StackPane(mini);
            miniBox.setPrefSize(52, 56);
            VBox text = new VBox(2, Ui.shadowed(c.getLabel(), Ui.title(20), Ui.TEXT, 2),
                    Ui.label("스킨 " + (skins[idx] == 0 ? "A" : "B") + " · " + c.getSkinName(skins[idx]), Ui.body(11), Ui.LAVENDER));
            row.getChildren().addAll(miniBox, text);
            row.setStyle("-fx-background-color: #6C63D9; -fx-border-color: #C9CCFF; -fx-border-width: 2; -fx-cursor: hand;");
            row.setOnMouseClicked(e -> toggle(idx));
        } else {
            VBox text = new VBox(2, Ui.shadowed("비어 있음", Ui.title(20), Ui.TEXT, 2),
                    Ui.label("카드를 눌러 추가", Ui.body(11), Ui.LAVENDER));
            row.getChildren().add(text);
            row.getStyleClass().add("panel-dashed");
        }
        return row;
    }

    private void begin() {
        if (picked.size() < Game.STARTING_PICKS) return;
        List<Hero> heroes = new ArrayList<>();
        for (int idx : picked) heroes.add(new Hero(classes[idx], skins[idx]));
        Game game = app.getGame() != null ? app.getGame() : app.newGame();
        game.start(heroes);
        app.show(new BattleScreen(app));
    }

    @Override
    public void onKey(KeyEvent e) {
        switch (e.getCode()) {
            case LEFT: setFocus((focus + 5) % 6); break;
            case RIGHT: setFocus((focus + 1) % 6); break;
            case UP: case DOWN: setFocus((focus + 3) % 6); break;
            case ENTER: case SPACE:
                if (picked.size() == Game.STARTING_PICKS && !picked.contains(focus)) begin();
                else toggle(focus);
                break;
            case A: skins[focus] = 0; refresh(); break;
            case B: skins[focus] = 1; refresh(); break;
            case ESCAPE: app.show(new TitleScreen(app)); break;
            default: break;
        }
    }
}
