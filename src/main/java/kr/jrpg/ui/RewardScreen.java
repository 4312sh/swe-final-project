package kr.jrpg.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import kr.jrpg.game.Game;
import kr.jrpg.item.Item;
import kr.jrpg.item.ItemCategory;
import kr.jrpg.item.RecruitItem;
import kr.jrpg.item.UpgradeItem;
import kr.jrpg.unit.Hero;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** W5 승리 보상: 회복 요약 + 아이템 3택1 (+ 강화·부활 대상 선택) */
public class RewardScreen extends Screen {
    private final Game game;
    private final List<Item> items;
    private final List<StackPane> cards = new ArrayList<>();
    private final HBox targetRow = new HBox(10);
    private final Button next = Ui.primaryButton("다음 스테이지  ▶", 230, 54);
    private final Label hint = Ui.label("", Ui.body(12), Ui.LAVENDER);
    private StackPane bottomWin;
    private int selected = -1;
    private Hero target;
    /** true = 카드를 고른 뒤 방향키로 대상 영웅을 고르는 중 */
    private boolean choosingTarget;

    public RewardScreen(App app, Map<Hero, int[]> healed) {
        super(app);
        this.game = app.getGame();
        this.items = game.rollRewards();
        addBackground(0.7);

        Label victory = Ui.label("VICTORY!", Ui.pixel(46), Ui.PINK);
        victory.setEffect(Ui.hardShadow(5));
        Label cleared = Ui.shadowed("스테이지 " + game.getStage() + " 클리어", Ui.title(30), Ui.TEXT, 2);
        VBox head = new VBox(10, victory, cleared);
        head.setAlignment(Pos.CENTER);
        head.setPrefWidth(W);
        getChildren().add(Ui.at(head, 0, 34));

        // 회복 요약
        HBox healBox = new HBox(14);
        healBox.setAlignment(Pos.CENTER);
        healBox.getChildren().add(Ui.label("HEAL+20%", Ui.silk(12), Ui.MINT));
        for (Map.Entry<Hero, int[]> e : healed.entrySet()) {
            int[] v = e.getValue();
            String text = e.getKey().getName() + " " + (v[0] == v[1] ? (v[1] == 0 ? "기절" : String.valueOf(v[1])) : v[0] + "→" + v[1]);
            healBox.getChildren().add(Ui.label(text, Ui.bodyBold(13), v[1] == 0 ? Ui.MUTED : Ui.TEXT));
        }
        healBox.setPadding(new Insets(0, 20, 0, 20));
        StackPane healWin = new StackPane(healBox);
        healWin.getStyleClass().add("win");
        healWin.setPrefHeight(48);
        StackPane healWrap = new StackPane(healWin);
        healWin.setMaxWidth(Region.USE_PREF_SIZE);
        healWrap.setPrefWidth(W);
        getChildren().add(Ui.at(healWrap, 0, 162));

        Label pick = Ui.shadowed("보상을 하나 고르세요", Ui.title(22), Ui.TEXT, 2);
        pick.setPrefWidth(W);
        pick.setAlignment(Pos.CENTER);
        getChildren().add(Ui.at(pick, 0, 230));

        // 카드 3장
        double totalW = items.size() * 370 + (items.size() - 1) * 22;
        double x0 = (W - totalW) / 2;
        for (int i = 0; i < items.size(); i++) {
            StackPane card = buildCard(i);
            cards.add(card);
            getChildren().add(Ui.at(card, x0 + i * 392, 270));
        }

        // 하단: 대상 선택 + 다음
        StackPane bottom = Ui.window(1152, 84);
        bottomWin = bottom;
        Region grow = new Region();
        HBox.setHgrow(grow, Priority.ALWAYS);
        targetRow.setAlignment(Pos.CENTER_LEFT);
        targetRow.setFillHeight(false);
        HBox bar = new HBox(14, targetRow, grow, next);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(0, 18, 0, 24));
        bottom.getChildren().add(bar);
        getChildren().add(Ui.at(bottom, 64, 610));
        next.setOnAction(e -> confirm());

        hint.setPrefWidth(W);
        hint.setAlignment(Pos.CENTER);
        getChildren().add(Ui.at(hint, 0, 588));

        if (!items.isEmpty()) select(0);
        else refreshTargets();
    }

    private StackPane buildCard(int index) {
        Item item = items.get(index);
        StackPane card = new StackPane();
        card.getStyleClass().add("card");
        card.setPrefSize(370, 312);
        card.setOnMouseClicked(e -> select(index));

        Pane content = new Pane();
        content.getChildren().add(Ui.at(Ui.tag(item.getCategory().getLabel(), categoryColor(item.getCategory()), Ui.DARK, Ui.bodyBold(12)), 22, 22));

        StackPane icon = new StackPane(iconFor(item));
        icon.getStyleClass().add("panel-dashed");
        icon.setPrefSize(326, 108);
        content.getChildren().add(Ui.at(icon, 22, 56));

        content.getChildren().add(Ui.at(Ui.shadowed(item.getName(), Ui.title(28), Ui.TEXT, 2), 22, 180));
        Label desc = Ui.label(item.getDescription(game.getParty()), Ui.body(12), Ui.TEXT);
        desc.setWrapText(true);
        desc.setMaxWidth(326);
        content.getChildren().add(Ui.at(desc, 22, 222));
        card.getChildren().add(content);
        return card;
    }

    /** 카드 가운데 그림: 영입은 캐릭터, 강화는 수치, 부활은 기절한 동료 */
    private Node iconFor(Item item) {
        if (item instanceof RecruitItem) {
            RecruitItem r = (RecruitItem) item;
            ImageView v = Ui.sprite(r.getHeroClass().getSpriteKey() + (r.getSkin() == 0 ? "_a" : "_b"), 1.15, false);
            return v;
        }
        if (item instanceof UpgradeItem) {
            UpgradeItem u = (UpgradeItem) item;
            HBox box = new HBox(12, Ui.shadowed("+" + u.getAmount(), Ui.pixel(30), Color.web("#FFB067"), 3),
                    Ui.shadowed(u.getStat().getLabel(), Ui.title(30), Ui.TEXT, 2));
            box.setAlignment(Pos.CENTER);
            return box;
        }
        if (item.getCategory() == ItemCategory.REVIVE) {
            HBox box = new HBox(10);
            box.setAlignment(Pos.CENTER);
            for (Hero h : game.getParty().getMembers()) {
                if (h.isFainted()) {
                    ImageView v = Ui.sprite(h.getSpriteKey(), 0.95, false);
                    v.setOpacity(0.6);
                    box.getChildren().add(v);
                }
            }
            return box;
        }
        return Ui.shadowed("HP +30%", Ui.pixel(24), Ui.MINT, 3);
    }

    private static Color categoryColor(ItemCategory c) {
        switch (c) {
            case RECRUIT: return Color.web("#6EE7A8");
            case UPGRADE: return Color.web("#FFB067");
            case REVIVE: return Color.web("#C9A2FF");
            default: return Color.web("#7FD3FF");
        }
    }

    private void select(int index) {
        selected = index;
        choosingTarget = false;
        for (int i = 0; i < cards.size(); i++) {
            StackPane c = cards.get(i);
            c.getStyleClass().remove("picked");
            c.getChildren().removeIf(n -> "pickedTag".equals(n.getId()));
            if (i == index) {
                c.getStyleClass().add("picked");
                Label tag = Ui.tag("선택됨", Ui.PINK, Ui.DARK, Ui.bodyBold(12));
                tag.setId("pickedTag");
                StackPane.setAlignment(tag, Pos.BOTTOM_LEFT);
                StackPane.setMargin(tag, new Insets(0, 0, 20, 22));
                c.getChildren().add(tag);
            }
        }
        Item item = items.get(index);
        target = null;
        if (item.needsTarget()) {
            for (Hero h : game.getParty().getMembers()) {
                if (item.canTarget(h)) {
                    target = h;
                    break;
                }
            }
        }
        refreshTargets();
    }

    private void refreshTargets() {
        targetRow.getChildren().clear();
        Item item = selected >= 0 ? items.get(selected) : null;
        if (item == null || !item.needsTarget()) {
            targetRow.getChildren().add(Ui.label(item == null ? "받을 수 있는 보상이 없어요" : "대상 선택이 필요 없는 보상입니다",
                    Ui.body(13), Ui.LAVENDER));
            next.setDisable(false);
            bottomWin.getStyleClass().setAll("win");
            setButton("다음 스테이지  ▶");
            hint.setText("← → 보상 고르기  ·  Enter 받고 다음 스테이지");
            return;
        }
        targetRow.getChildren().add(Ui.shadowed(item.getCategory() == ItemCategory.REVIVE ? "부활 대상" : "강화 대상", Ui.title(20), Ui.TEXT, 2));
        for (Hero h : game.getParty().getMembers()) {
            boolean ok = item.canTarget(h);
            String text = h.getName();
            if (item instanceof UpgradeItem && h == target) {
                UpgradeItem u = (UpgradeItem) item;
                int cur = h.getStats().get(u.getStat());
                text += " " + cur + "→" + (cur + u.getAmount());
            }
            HBox chip = new HBox(6, Ui.label(text, Ui.bodyBold(13), ok ? Ui.TEXT : Ui.MUTED), Ui.elementChip(h.getDefElement()));
            chip.setAlignment(Pos.CENTER_LEFT);
            chip.setPadding(new Insets(6, 10, 6, 10));
            chip.setMaxHeight(Region.USE_PREF_SIZE);
            boolean on = choosingTarget && h == target;
            if (on) chip.getChildren().add(0, Ui.label(">", Ui.silk(14), Ui.PINK));
            chip.setStyle("-fx-background-color: " + (on ? "#6C63D9" : "#2B2B6E") + "; -fx-border-color: "
                    + (on ? "#FF9ED2" : "#C9CCFF") + "; -fx-border-width: 2;" + (ok ? " -fx-cursor: hand;" : ""));
            if (!ok) chip.setOpacity(0.45);
            else chip.setOnMouseClicked(e -> {
                target = h;
                choosingTarget = true;
                refreshTargets();
            });
            if (!choosingTarget) chip.setOpacity(ok ? 0.75 : 0.35);
            targetRow.getChildren().add(chip);
        }
        next.setDisable(target == null);
        bottomWin.getStyleClass().setAll(choosingTarget ? "win-pink" : "win");   // 대상 고르는 중이면 하단 창 강조
        if (choosingTarget) {
            setButton("적용하고 다음  ▶");
            hint.setText("← → 대상 고르기  ·  Enter 적용  ·  Esc 보상 다시 고르기");
        } else {
            setButton("대상 고르기  ▶");
            hint.setText("← → 보상 고르기  ·  Enter 이 보상으로 결정 (다음에 대상 선택)");
        }
    }

    private void cycleTarget(int delta) {
        if (selected < 0 || !items.get(selected).needsTarget()) return;
        Item item = items.get(selected);
        List<Hero> ok = new ArrayList<>();
        for (Hero h : game.getParty().getMembers()) {
            if (item.canTarget(h)) ok.add(h);
        }
        if (ok.isEmpty()) return;
        int i = Math.max(0, ok.indexOf(target));
        target = ok.get((i + delta + ok.size()) % ok.size());
        refreshTargets();
    }

    private void setButton(String text) {
        next.setGraphic(Ui.label(text, Ui.title(22), Ui.DARK));
    }

    /** Enter / 버튼: 대상이 필요한 보상이면 먼저 대상 고르기 단계로, 아니면 바로 받기 */
    private void confirm() {
        Item item = selected >= 0 ? items.get(selected) : null;
        if (item != null && item.needsTarget() && !choosingTarget) {
            choosingTarget = true;
            refreshTargets();
            return;
        }
        claim();
    }

    private void claim() {
        Item item = selected >= 0 ? items.get(selected) : null;
        if (item != null && item.needsTarget() && target == null) return;
        game.claimReward(item, target);
        app.show(new BattleScreen(app));
    }

    @Override
    public void onKey(KeyEvent e) {
        KeyCode k = e.getCode();
        if (choosingTarget) {
            // 대상 고르기 단계: 방향키 = 대상 이동, Enter = 적용, Esc = 카드 고르기로
            if (k == KeyCode.LEFT || k == KeyCode.UP) cycleTarget(-1);
            else if (k == KeyCode.RIGHT || k == KeyCode.DOWN || k == KeyCode.TAB) cycleTarget(1);
            else if ((k == KeyCode.ENTER || k == KeyCode.SPACE) && !next.isDisabled()) claim();
            else if (k == KeyCode.ESCAPE || k == KeyCode.BACK_SPACE) {
                choosingTarget = false;
                refreshTargets();
            }
            return;
        }
        // 카드 고르기 단계
        if (k == KeyCode.LEFT && !items.isEmpty()) select((selected + items.size() - 1) % items.size());
        else if (k == KeyCode.RIGHT && !items.isEmpty()) select((selected + 1) % items.size());
        else if ((k == KeyCode.ENTER || k == KeyCode.SPACE) && !next.isDisabled()) confirm();
    }
}
