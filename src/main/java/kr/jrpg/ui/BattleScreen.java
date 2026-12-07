package kr.jrpg.ui;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.effect.BlurType;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;
import kr.jrpg.game.Battle;
import kr.jrpg.game.BattleEvent;
import kr.jrpg.game.Game;
import kr.jrpg.game.PlayerCommand;
import kr.jrpg.skill.AttackSkill;
import kr.jrpg.skill.HealSkill;
import kr.jrpg.skill.Skill;
import kr.jrpg.skill.SwapSkill;
import kr.jrpg.type.DamageType;
import kr.jrpg.type.Element;
import kr.jrpg.type.TargetType;
import kr.jrpg.unit.Enemy;
import kr.jrpg.unit.Hero;
import kr.jrpg.unit.Party;
import kr.jrpg.unit.Unit;
import kr.jrpg.util.Josa;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * W3 전투 화면.
 *
 * 흐름: 출전 영웅마다 [명령 → (스킬) → 대상] 선택 → battle.playRound() →
 *       돌려받은 BattleEvent 목록을 차례로 연출 → 교체 / 승리 / 패배 처리
 */
public class BattleScreen extends Screen {

    private enum Phase { INTRO, COMMAND, SKILL, TARGET, BUSY, SWAP, OVER }

    // 아군은 왼쪽(오른쪽을 바라봄), 적은 오른쪽(왼쪽을 바라봄). 피그마 V2-D8 좌표를 좌우 반전한 값
    private static final double[][] HERO_POS = {{402, 266}, {312, 382}};
    private static final double[][] ENEMY_POS = {{822, 280}, {668, 348}};
    private static final double[][] BENCH_POS = {{180, 262}, {94, 372}, {196, 462}, {66, 470}};

    private final Game game;
    private final Battle battle;
    private final Party party;

    // 레이어
    private final Pane field = new Pane();
    private final Pane fx = new Pane();
    private final Pane hud = new Pane();
    private final Pane overlay = new Pane();

    // 상단 바
    private final Label stageLabel = Ui.shadowed("", Ui.silk(14), Ui.PINK, 2);
    private final Label message = Ui.shadowed("", Ui.title(24), Ui.TEXT, 2);
    private final HBox orderBox = new HBox(6);

    // 하단 창
    private final StackPane commandWin = Ui.window(240, 212);
    private final StackPane statusWin = Ui.window(996, 212);
    private final StackPane skillWin = Ui.window(296, 176, true);
    private MenuList commandMenu;
    private MenuList skillMenu;

    // 유닛 그림
    private final Map<Unit, UnitView> views = new LinkedHashMap<>();
    /** 연출 중 화면에 보이는 HP/MP (이벤트를 하나씩 반영) */
    private final Map<Unit, int[]> shown = new HashMap<>();
    private final Map<Hero, Gauge[]> statusGauges = new HashMap<>();
    private final Map<Hero, Label[]> statusNumbers = new HashMap<>();

    // 입력 상태
    private Phase phase = Phase.INTRO;
    private final List<Hero> choosing = new ArrayList<>();
    private final Map<Hero, PlayerCommand> decided = new LinkedHashMap<>();
    private int heroIndex;
    private Skill pendingSkill;
    private Phase returnPhase;
    private List<Unit> targets = new ArrayList<>();
    private int targetIndex;
    private Node targetMarks;
    private Node choosingTag;
    /** 연출 속도 기본 배율. 1.0 이 원래 속도. 더 빠르게/느리게 하려면 이 값만 바꾼다 */
    private static final double BASE_RATE = 1.3;
    /** 2배속 토글 상태. static 이라 스테이지가 바뀌어도(화면을 새로 만들어도) 유지된다 */
    private static boolean fast;
    private final Label speedChip = Ui.outlineChip("", Ui.LAVENDER);
    private final String speedChipOff = Ui.outlineChip("", Ui.LAVENDER).getStyle();
    private final String speedChipOn = Ui.outlineChip("", Ui.PINK).getStyle();
    private Animation playing;
    private StackPane logWin;
    private List<Integer> swapSlots = new ArrayList<>();
    private static final SwapSkill SWAP = new SwapSkill();   // 전투 메뉴의 '교체' 에 쓰는 스킬

    public BattleScreen(App app) {
        super(app);
        this.game = app.getGame();
        this.battle = game.startStage();
        this.party = game.getParty();

        addBackground(0);
        getChildren().addAll(field, fx, hud, overlay);
        fx.setMouseTransparent(true);

        buildTopBar();
        hud.getChildren().add(Ui.at(commandWin, 16, 492));
        hud.getChildren().add(Ui.at(statusWin, 268, 492));
        hud.getChildren().add(Ui.at(skillWin, 950, 296));
        skillWin.setVisible(false);

        syncShown();
        layoutUnits();
        buildStatus();
        refreshOrder();
    }

    @Override
    public void onShown() {
        playIntro();
    }

    // ───────────────────────── 화면 구성 ─────────────────────────

    private void buildTopBar() {
        StackPane top = Ui.window(1248, 58);
        Region div = new Region();
        div.setPrefSize(2, 26);
        div.setStyle("-fx-background-color: #8A8FE0;");
        Region grow = new Region();
        HBox.setHgrow(grow, Priority.ALWAYS);
        Label log = Ui.outlineChip("LOG", Ui.LAVENDER);
        log.setFont(Ui.silk(12));
        log.setStyle(log.getStyle() + "-fx-cursor: hand;");
        log.setOnMouseClicked(e -> toggleLog());
        speedChip.setOnMouseClicked(e -> toggleSpeed());
        Tooltip.install(speedChip, new Tooltip("전투 연출 속도 1배속 / 2배속 (F 키)"));
        refreshSpeedChip();
        orderBox.setAlignment(Pos.CENTER_LEFT);
        // 공간이 모자라면 메시지만 줄어들고(…), 스테이지·순서·속도·LOG 는 항상 다 보이게
        for (Region r : new Region[]{stageLabel, orderBox, speedChip, log}) r.setMinWidth(Region.USE_PREF_SIZE);
        message.setMinWidth(0);
        HBox bar = new HBox(16, stageLabel, div, message, grow, orderBox, speedChip, log);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(0, 20, 0, 22));
        top.getChildren().add(bar);
        hud.getChildren().add(Ui.at(top, 16, 16));
        updateStageLabel();
    }

    /** 현재 연출 배율 (기본 배율 × 2배속이면 2) */
    private static double rate() {
        return fast ? BASE_RATE * 2 : BASE_RATE;
    }

    private void toggleSpeed() {
        fast = !fast;
        refreshSpeedChip();
        if (playing != null) playing.setRate(rate());   // 진행 중인 연출에도 바로 적용
    }

    private void refreshSpeedChip() {
        speedChip.setText(fast ? "속도 ×2" : "속도 ×1");
        speedChip.setStyle((fast ? speedChipOn : speedChipOff) + "-fx-cursor: hand;");
        speedChip.setTextFill(fast ? Ui.PINK : Ui.TEXT);
    }

    private void updateStageLabel() {
        stageLabel.setText("STAGE " + game.getStage() + "   ROUND " + battle.getRound());
    }

    /** 현재 실제 HP/MP 를 화면용 값으로 복사 */
    private void syncShown() {
        shown.clear();
        for (Hero h : party.getMembers()) shown.put(h, new int[]{h.getHp(), h.getMp()});
        for (Enemy e : battle.getEnemies()) shown.put(e, new int[]{e.getHp(), e.getMp()});
    }

    /** 출전·대기·적 위치에 스프라이트를 다시 배치 */
    private void layoutUnits() {
        for (UnitView v : views.values()) v.stopBob();
        views.clear();
        field.getChildren().clear();

        // 적
        List<Enemy> enemies = battle.getEnemies();
        for (int i = 0; i < enemies.size(); i++) {
            Enemy e = enemies.get(i);
            if (e.isFainted()) continue;
            double scale = Ui.spriteScale(e);
            double bottom = ENEMY_POS[i][1] + (scale > 2 ? 14 : 0);
            UnitView v = new UnitView(e, ENEMY_POS[i][0], bottom, scale);
            addShadow(v);
            field.getChildren().add(v.root);
            Pane plate = v.buildPlate();
            plate.setPrefWidth(166);
            field.getChildren().add(Ui.at(plate, v.cx - 83 + (i == 0 ? 40 : -30), Math.max(84, v.top() - 58)));
            v.plateHp.set(shown.get(e)[0], e.getMaxHp(), false);
            views.put(e, v);
        }

        // 대기 (뒤쪽에 작게)
        List<Hero> bench = party.getBench();
        if (!bench.isEmpty()) {
            Label tag = Ui.outlineChip("BENCH · 교대 대기", Ui.LAVENDER);
            tag.setFont(Ui.silk(11));
            field.getChildren().add(Ui.at(tag, 40, 96));
        }
        for (int i = 0; i < bench.size() && i < BENCH_POS.length; i++) {
            Hero h = bench.get(i);
            UnitView v = new UnitView(h, BENCH_POS[i][0], BENCH_POS[i][1], 1.35);
            v.root.setOpacity(0.55);
            if (h.isFainted()) v.showFainted();
            field.getChildren().add(v.root);
            Label name = Ui.shadowed(h.getName() + (h.isFainted() ? " (기절)" : ""), Ui.body(11), Ui.TEXT, 1);
            name.setOpacity(0.8);
            centerLabel(name, v.cx, v.bottom + 4);
            field.getChildren().add(name);
            views.put(h, v);
        }

        // 출전 영웅
        for (int slot = 0; slot < Party.ACTIVE_SLOTS; slot++) {
            Hero h = party.getActive(slot);
            if (h == null) continue;
            UnitView v = new UnitView(h, HERO_POS[slot][0], HERO_POS[slot][1], 2.0);
            addShadow(v);
            field.getChildren().add(v.root);
            v.nameLabel = Ui.shadowed(h.getName(), Ui.title(20), Ui.TEXT, 2);
            centerLabel(v.nameLabel, v.cx, v.bottom + 6);
            field.getChildren().add(v.nameLabel);
            if (h.isFainted()) v.showFainted();
            views.put(h, v);
        }

        int i = 0;
        for (UnitView v : views.values()) {
            if (!v.unit.isFainted()) v.startBob(i++ * 170);
            Unit u = v.unit;
            v.root.setOnMouseEntered(e -> hoverTarget(u));
            v.root.setOnMouseClicked(e -> clickTarget(u));
        }
    }

    private void addShadow(UnitView v) {
        Ellipse s = new Ellipse(v.cx, v.bottom - 4, v.width() * 0.36, 10);
        s.setFill(Color.web("#14123A"));
        s.setOpacity(0.35);
        field.getChildren().add(s);
    }

    private static void centerLabel(Label l, double cx, double y) {
        l.setMinWidth(160);
        l.setAlignment(Pos.CENTER);
        l.relocate(cx - 80, y);
    }

    /** 파티 상태 창: 출전 2줄 + BENCH 구분선 + 대기 줄 */
    private void buildStatus() {
        statusGauges.clear();
        statusNumbers.clear();
        VBox rows = new VBox(2);
        rows.setPadding(new Insets(14, 22, 10, 18));
        int benchCount = party.getBench().size();
        double rowH = benchCount >= 4 ? 26 : 30;
        for (Hero h : party.getActive()) rows.getChildren().add(statusRow(h, rowH));
        if (benchCount > 0) {
            HBox sep = new HBox(8, Ui.label("BENCH", Ui.silk(10), Ui.MINT), line(870));
            sep.setAlignment(Pos.CENTER_LEFT);
            sep.setPadding(new Insets(4, 0, 2, 2));
            rows.getChildren().add(sep);
            for (Hero h : party.getBench()) rows.getChildren().add(statusRow(h, rowH));
        }
        statusWin.getChildren().setAll(rows);
        StackPane.setAlignment(rows, Pos.TOP_LEFT);
    }

    private static Node line(double w) {
        Line l = new Line(0, 0, w, 0);
        l.setStroke(Color.web("#8A8FE0"));
        l.setStrokeWidth(2);
        return l;
    }

    private HBox statusRow(Hero h, double rowH) {
        boolean active = party.isActive(h);
        Label cursor = Ui.label(">", Ui.silk(14), Ui.PINK);
        cursor.setMinWidth(16);
        cursor.setVisible(false);
        Label name = Ui.shadowed(h.getName(), Ui.title(20), active ? Ui.TEXT : Ui.MUTED, 2);
        name.setMinWidth(78);
        Label chip = Ui.elementChip(h.getDefElement());
        Gauge hp = new Gauge(186, 16, Ui.HP);
        Gauge mp = new Gauge(150, 16, Ui.MP);
        Label hpNum = Ui.label("", Ui.pixel(14), Ui.TEXT);
        hpNum.setMinWidth(112);
        hpNum.setAlignment(Pos.CENTER_RIGHT);
        Label mpNum = Ui.label("", Ui.pixel(14), Ui.TEXT);
        mpNum.setMinWidth(98);
        mpNum.setAlignment(Pos.CENTER_RIGHT);
        Label status = Ui.label("", Ui.bodyBold(12), Ui.TEXT);
        Region grow = new Region();
        HBox.setHgrow(grow, Priority.ALWAYS);
        Label hpLabel = Ui.label("HP", Ui.silk(16), Ui.PINK);
        Label mpLabel = Ui.label("MP", Ui.silk(16), Ui.MP);
        HBox row = new HBox(10, cursor, name, chip, hpLabel, hp, hpNum, Ui.spacer(10, 1), mpLabel, mp, mpNum, grow, status);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPrefHeight(rowH);
        row.setMinHeight(rowH);
        row.setPadding(new Insets(0, 8, 0, 6));
        if (!active) {
            hp.setOpacity(0.7);
            mp.setOpacity(0.7);
        }
        row.setUserData(new Object[]{cursor, status, h});
        statusGauges.put(h, new Gauge[]{hp, mp});
        statusNumbers.put(h, new Label[]{hpNum, mpNum, status, cursor});
        updateStatus(h, false);
        return row;
    }

    private void updateStatus(Hero h, boolean animate) {
        Gauge[] g = statusGauges.get(h);
        Label[] n = statusNumbers.get(h);
        if (g == null) return;
        int[] s = shown.get(h);
        g[0].set(s[0], h.getMaxHp(), animate);
        g[1].set(s[1], h.getMaxMp(), animate);
        n[0].setText(s[0] + "/" + h.getMaxHp());
        n[1].setText(s[1] + "/" + h.getMaxMp());
        n[0].setTextFill(s[0] <= 0 ? Ui.MUTED : Ui.TEXT);
    }

    /** 오른쪽 상태 글자 + 커서 (행동 선택 중 / 결정됨 / 대기 / 기절) */
    private void refreshStatusLabels() {
        Hero current = currentHero();
        for (Hero h : party.getMembers()) {
            Label[] n = statusNumbers.get(h);
            if (n == null) continue;
            Label status = n[2];
            boolean isCurrent = h == current && (phase == Phase.COMMAND || phase == Phase.SKILL || phase == Phase.TARGET);
            n[3].setVisible(isCurrent);
            Node row = n[3].getParent();
            row.setStyle(isCurrent ? "-fx-background-color: #6C63D9; -fx-background-radius: 2;" : "");
            if (h.isFainted() || shown.get(h)[0] <= 0) {
                status.setText("기절");
                status.setTextFill(Ui.MUTED);
            } else if (!party.isActive(h)) {
                status.setText("대기");
                status.setTextFill(Ui.LAVENDER);
            } else if (isCurrent) {
                status.setText("행동 선택 중");
                status.setTextFill(Ui.PINK);
            } else if (decided.containsKey(h)) {
                status.setText("행동 결정됨 ✓");
                status.setTextFill(Ui.TEXT);
            } else {
                status.setText("");
            }
        }
        for (Hero h : party.getActive()) {
            UnitView v = views.get(h);
            if (v != null && v.nameLabel != null) v.nameLabel.setText(h.getName() + (decided.containsKey(h) ? " ✓" : ""));
        }
    }

    /** 상단 ORDER: 이번 라운드 예상 행동 순서 */
    private void refreshOrder() {
        orderBox.getChildren().clear();
        orderBox.getChildren().add(Ui.label("ORDER", Ui.silk(11), Ui.MINT));
        List<Unit> order = battle.getTurnOrder();
        for (int i = 0; i < order.size(); i++) {
            Unit u = order.get(i);
            if (i > 0) orderBox.getChildren().add(Ui.label(">", Ui.silk(11), Ui.LAVENDER));
            orderBox.getChildren().add(Ui.outlineChip(u.getName() + " " + u.getSpeed(), u.isHero() ? Ui.MINT : Ui.HP));
        }
    }

    // ───────────────────────── 라운드 입력 ─────────────────────────

    private void playIntro() {
        phase = Phase.INTRO;
        boolean boss = battle.getEnemies().stream().anyMatch(e -> e.getType().isBoss());
        StringBuilder names = new StringBuilder();
        for (Enemy e : battle.getEnemies()) {
            if (names.length() > 0) names.append(" · ");
            names.append(e.getName());
        }
        message.setText(names + " 등장!");
        Node banner = banner(boss ? "BOSS · STAGE " + game.getStage() : "STAGE " + game.getStage(), names + " 등장!", boss);
        Animation a = bannerAnim(banner, 1300);
        a.setOnFinished(e -> beginRound());
        a.play();
    }

    private void beginRound() {
        updateStageLabel();
        refreshOrder();
        decided.clear();
        choosing.clear();
        choosing.addAll(party.getActiveAlive());
        heroIndex = 0;
        startChoosing();
    }

    private Hero currentHero() {
        return heroIndex < choosing.size() ? choosing.get(heroIndex) : null;
    }

    /** 현재 영웅의 명령 창 */
    private void startChoosing() {
        Hero h = currentHero();
        if (h == null) {
            executeRound();
            return;
        }
        phase = Phase.COMMAND;
        skillWin.setVisible(false);
        clearTargetMarks();
        message.setText(Josa.eunNeun(h.getName()) + " 무엇을 할까요?");

        commandMenu = new MenuList(Ui.title(24), 38);
        commandMenu.addItem("공격", null, true)
                .addItem("스킬", null, true)
                .addItem("방어", null, true)
                .addItem("교체", null, !swapCandidates().isEmpty());
        commandMenu.setOnActivate(this::onCommand);
        VBox box = new VBox(6, Ui.label(h.getName() + "의 행동 " + (heroIndex + 1) + "/" + choosing.size(), Ui.body(12), Ui.LAVENDER), commandMenu);
        box.setPadding(new Insets(16, 14, 12, 14));
        commandWin.getChildren().setAll(box);
        StackPane.setAlignment(box, Pos.TOP_LEFT);

        showChoosingTag(h);
        refreshStatusLabels();
    }

    private void showChoosingTag(Hero h) {
        if (choosingTag != null) fx.getChildren().remove(choosingTag);
        UnitView v = views.get(h);
        if (v == null) return;
        Label tag = Ui.tag("행동 선택 중", Ui.PINK, Ui.DARK, Ui.bodyBold(12));
        tag.setEffect(Ui.hardShadow(3));
        tag.relocate(v.cx + v.width() / 2 + 8, v.top() + v.height() * 0.4);
        choosingTag = tag;
        fx.getChildren().add(tag);
    }

    private void onCommand(int index) {
        Hero h = currentHero();
        switch (index) {
            case 0:
                pendingSkill = h.getBasicAttack();
                returnPhase = Phase.COMMAND;
                startTargeting();
                break;
            case 1:
                openSkillMenu();
                break;
            case 2:
                decide(new PlayerCommand(h, h.getGuard(), null));
                break;
            case 3:
                openSwapOverlay(h);
                break;
            default:
                break;
        }
    }

    /** 이번 라운드에 교체해서 들어올 수 있는 동료: 대기 중인 생존자 중, 다른 영웅이 이미 교체로 고르지 않은 동료 */
    private List<Hero> swapCandidates() {
        List<Hero> list = new ArrayList<>(party.getBenchAlive());
        for (PlayerCommand c : decided.values()) {
            if (c.skill() instanceof SwapSkill) list.remove(c.target());
        }
        return list;
    }

    /** 전투 메뉴 '교체': 대기 동료를 고르면 그 영웅의 행동이 교체로 결정된다 (Esc 로 취소) */
    private void openSwapOverlay(Hero h) {
        List<Hero> candidates = swapCandidates();
        if (candidates.isEmpty()) return;
        List<Hero> blocked = new ArrayList<>(party.getBenchAlive());
        blocked.removeAll(candidates);

        phase = Phase.SWAP;
        SwapOverlay swap = new SwapOverlay(party, party.slotOf(h), battle.getEnemiesAlive(), chosen -> {
            overlay.getChildren().clear();
            decide(new PlayerCommand(h, SWAP, chosen));
        }, true, blocked);
        swap.setOnCancel(() -> {
            overlay.getChildren().clear();
            startChoosing();   // 명령 메뉴로 돌아가기
        });
        overlay.getChildren().setAll(swap);
        message.setText(Josa.eunNeun(h.getName()) + " 누구와 교체할까요?");
    }

    private void openSkillMenu() {
        Hero h = currentHero();
        phase = Phase.SKILL;
        skillMenu = new MenuList(Ui.title(20), 34);
        List<Skill> skills = h.getSkills();
        for (Skill s : skills) skillMenu.addItem(s.getName(), s.getSummary(), h.canPay(s.getMpCost()));
        skillMenu.addItem("잠긴 슬롯", "확장 예정", false);

        Label desc = Ui.label("", Ui.body(11), Ui.LAVENDER);
        desc.setWrapText(true);
        desc.setMaxWidth(262);
        skillMenu.setOnSelect(i -> desc.setText(i < skills.size()
                ? skills.get(i).getDescription() + (h.canPay(skills.get(i).getMpCost()) ? "" : " · MP 부족")
                : ""));
        skillMenu.setOnActivate(i -> {
            pendingSkill = skills.get(i);
            returnPhase = Phase.SKILL;
            if (pendingSkill.getTargetType().needsChoice()) startTargeting();
            else decide(new PlayerCommand(h, pendingSkill, null));
        });
        if (skillMenu.getSelected() >= 0) desc.setText(skills.get(skillMenu.getSelected()).getDescription());
        else desc.setText("MP 가 부족해요. Esc 로 돌아가기");

        Region grow = new Region();
        HBox.setHgrow(grow, Priority.ALWAYS);
        HBox head = new HBox(Ui.shadowed("스킬 · " + h.getName(), Ui.title(20), Ui.TEXT, 2), grow,
                Ui.label("MP " + h.getMp() + "/" + h.getMaxMp(), Ui.silk(11), Ui.MINT));
        head.setAlignment(Pos.CENTER_LEFT);
        VBox box = new VBox(8, head, skillMenu, desc);
        box.setPadding(new Insets(14, 16, 12, 16));
        skillWin.getChildren().setAll(box);
        StackPane.setAlignment(box, Pos.TOP_LEFT);
        skillWin.setVisible(true);
    }

    private void startTargeting() {
        Hero h = currentHero();
        phase = Phase.TARGET;
        targets = new ArrayList<>(pendingSkill.getTargetType() == TargetType.ENEMY ? battle.opponentsOf(h) : battle.alliesOf(h));
        targetIndex = 0;
        // 상성이 가장 좋은 적에 커서를 먼저 둔다
        if (pendingSkill.getElement() != null) {
            for (int i = 0; i < targets.size(); i++) {
                if (multiplierOn(targets.get(i)) > multiplierOn(targets.get(targetIndex))) targetIndex = i;
            }
        }
        message.setText(pendingSkill.getName() + " · 대상을 고르세요");
        showTargetMarks();
        refreshStatusLabels();
    }

    private double multiplierOn(Unit u) {
        return pendingSkill.getElement() == null ? 1.0 : pendingSkill.getElement().against(u.getDefElement());
    }

    private void showTargetMarks() {
        clearTargetMarks();
        Pane marks = new Pane();
        boolean enemySide = pendingSkill.getTargetType() == TargetType.ENEMY;
        for (int i = 0; i < targets.size(); i++) {
            Unit u = targets.get(i);
            UnitView v = views.get(u);
            if (v == null) continue;
            boolean sel = i == targetIndex;
            String text;
            if (pendingSkill instanceof HealSkill) {
                text = "회복 +" + ((HealSkill) pendingSkill).amountFor(currentHero());
            } else {
                text = Element.describe(multiplierOn(u));
            }
            if (sel) {
                Ellipse ring = new Ellipse(v.cx, v.bottom - 2, v.width() * 0.48, 15);
                ring.setFill(Color.TRANSPARENT);
                ring.setStroke(enemySide ? Ui.PINK : Ui.MINT);
                ring.setStrokeWidth(3);
                ring.getStrokeDashArray().addAll(8.0, 6.0);
                marks.getChildren().add(ring);
                Label tag = Ui.tag((enemySide ? "TARGET  " : "ALLY  ") + text, enemySide ? Ui.PINK : Ui.MINT, Ui.DARK, Ui.bodyBold(12));
                tag.setEffect(Ui.hardShadow(3));
                tag.relocate(v.cx - 80, v.bottom + 14);
                marks.getChildren().add(tag);
            } else if (!(pendingSkill instanceof HealSkill)) {
                Label tag = Ui.outlineChip(text, Ui.LAVENDER);
                tag.setFont(Ui.body(11));
                tag.relocate(v.cx - 52, v.bottom + 14);
                marks.getChildren().add(tag);
            }
        }
        targetMarks = marks;
        fx.getChildren().add(marks);
    }

    private void clearTargetMarks() {
        if (targetMarks != null) fx.getChildren().remove(targetMarks);
        targetMarks = null;
    }

    private void hoverTarget(Unit u) {
        if (phase != Phase.TARGET) return;
        int i = targets.indexOf(u);
        if (i >= 0 && i != targetIndex) {
            targetIndex = i;
            showTargetMarks();
        }
    }

    private void clickTarget(Unit u) {
        if (phase != Phase.TARGET) return;
        int i = targets.indexOf(u);
        if (i < 0) return;
        targetIndex = i;
        confirmTarget();
    }

    private void confirmTarget() {
        decide(new PlayerCommand(currentHero(), pendingSkill, targets.get(targetIndex)));
    }

    private void decide(PlayerCommand cmd) {
        decided.put(cmd.actor(), cmd);
        skillWin.setVisible(false);
        clearTargetMarks();
        heroIndex++;
        startChoosing();
    }

    /** Esc: 한 단계 뒤로 */
    private void back() {
        switch (phase) {
            case TARGET:
                clearTargetMarks();
                if (returnPhase == Phase.SKILL) {
                    phase = Phase.SKILL;
                    message.setText(Josa.eunNeun(currentHero().getName()) + " 무엇을 할까요?");
                } else {
                    startChoosing();
                }
                break;
            case SKILL:
                skillWin.setVisible(false);
                phase = Phase.COMMAND;
                break;
            case COMMAND:
                if (heroIndex > 0) {
                    heroIndex--;
                    decided.remove(currentHero());
                    startChoosing();
                }
                break;
            default:
                break;
        }
    }

    // ───────────────────────── 라운드 실행 & 연출 ─────────────────────────

    private void executeRound() {
        phase = Phase.BUSY;
        if (choosingTag != null) fx.getChildren().remove(choosingTag);
        commandWin.getChildren().setAll(centered(Ui.label("행동 중…", Ui.title(22), Ui.LAVENDER)));
        refreshStatusLabels();

        List<BattleEvent> events = battle.playRound(new ArrayList<>(decided.values()));
        decided.clear();
        playGroups(group(events), 0);
    }

    private static Node centered(Node n) {
        StackPane p = new StackPane(n);
        return p;
    }

    /** 이벤트를 '행동 1개 + 그 결과들' 묶음으로 나눈다 */
    private static List<List<BattleEvent>> group(List<BattleEvent> events) {
        List<List<BattleEvent>> groups = new ArrayList<>();
        List<BattleEvent> cur = null;
        for (BattleEvent e : events) {
            boolean starts = e instanceof BattleEvent.Action || e instanceof BattleEvent.Retarget
                    || e instanceof BattleEvent.Skip || e instanceof BattleEvent.RoundEnd;
            boolean continuesRetarget = e instanceof BattleEvent.Action && cur != null
                    && !cur.isEmpty() && cur.get(cur.size() - 1) instanceof BattleEvent.Retarget;
            if (starts && !continuesRetarget) {
                cur = new ArrayList<>();
                groups.add(cur);
            }
            if (cur == null) {
                cur = new ArrayList<>();
                groups.add(cur);
            }
            cur.add(e);
        }
        return groups;
    }

    private void playGroups(List<List<BattleEvent>> groups, int index) {
        if (index >= groups.size()) {
            afterRound();
            return;
        }
        Animation a = animateGroup(groups.get(index));
        a.setOnFinished(e -> playGroups(groups, index + 1));
        play(a);
    }

    private void play(Animation a) {
        playing = a;
        a.setRate(rate());
        a.play();
    }

    private Animation animateGroup(List<BattleEvent> group) {
        SequentialTransition seq = new SequentialTransition();
        BattleEvent.Action action = null;
        List<BattleEvent> effects = new ArrayList<>();
        for (BattleEvent e : group) {
            if (e instanceof BattleEvent.Action) action = (BattleEvent.Action) e;
            else if (e instanceof BattleEvent.Retarget || e instanceof BattleEvent.Skip) {
                seq.getChildren().addAll(run(() -> message.setText(e.describe())), pause(520));
            } else if (e instanceof BattleEvent.RoundEnd) {
                seq.getChildren().addAll(run(() -> {
                    message.setText("라운드 " + ((BattleEvent.RoundEnd) e).round() + " 종료");
                    syncShown();
                    for (Hero h : party.getMembers()) updateStatus(h, true);
                    for (UnitView v : views.values()) if (v.plateHp != null) v.plateHp.set(v.unit.getHp(), v.unit.getMaxHp(), true);
                }), pause(420));
            } else {
                effects.add(e);
            }
        }
        if (action != null) seq.getChildren().add(animateAction(action, effects));
        return seq;
    }

    /** 행동 1개: 접근(도약/돌진/투사체) → 결과 연출 → 복귀 */
    private Animation animateAction(BattleEvent.Action a, List<BattleEvent> effects) {
        UnitView actor = views.get(a.actor());
        UnitView target = views.get(a.target());
        Skill skill = a.skill();
        SequentialTransition seq = new SequentialTransition();

        seq.getChildren().add(run(() -> {
            message.setText(a.describe());
            int[] s = shown.get(a.actor());
            s[1] = Math.max(0, s[1] - skill.getMpCost());
            if (a.actor() instanceof Hero) updateStatus((Hero) a.actor(), true);
        }));
        if (skill.getMpCost() > 0 && a.actor() instanceof Hero) seq.getChildren().add(skillBanner(skill.getName()));

        // 교체: 공격 연출 대신, 자리를 바꾼 뒤 배치와 상태 창을 새로 그린다.
        // (이후 이벤트의 적 공격이 들어온 영웅의 '출전 자리'를 향하도록 이 시점에 바로 갱신)
        // HP/MP 표시값(shown)은 건드리지 않아서, 이번 라운드의 피해 연출은 그대로 이어진다.
        if (skill instanceof SwapSkill) {
            seq.getChildren().add(pause(350));
            for (BattleEvent e : effects) {
                if (e instanceof BattleEvent.Swap) {
                    seq.getChildren().addAll(run(() -> {
                        message.setText(e.describe());
                        layoutUnits();
                        buildStatus();
                        refreshStatusLabels();
                    }), pause(550));
                }
            }
            return seq;
        }

        boolean attack = skill instanceof AttackSkill && target != null && target != actor;
        boolean ranged = attack && (a.actor() instanceof Hero
                ? !((Hero) a.actor()).getHeroClass().isMelee()
                : ((AttackSkill) skill).getDamageType() == DamageType.MAGIC);

        Animation results = effectsAnim(effects);
        if (actor == null) {
            seq.getChildren().add(results);
            return seq;
        }

        if (attack && !ranged) {
            double dir = a.actor().isHero() ? -1 : 1;  // 영웅은 적의 왼쪽 앞에, 적은 영웅의 오른쪽 앞에 착지
            double landX = target.cx + dir * (target.width() * 0.5 + actor.width() * 0.25);
            double dx = landX - actor.cx;
            double dy = target.bottom - actor.bottom;
            actor.stopBob();
            actor.root.toFront();   // 뛰어든 쪽이 앞에 그려지도록
            seq.getChildren().addAll(
                    tween(actor.root, 160, -dx * 0.04, 0, Interpolator.EASE_OUT),   // 반동
                    run(() -> actor.showAction(true)),
                    leap(actor.root, 330, dx, dy, -70),
                    results,
                    pause(140),
                    leap(actor.root, 300, 0, 0, -40),
                    run(() -> { actor.showAction(false); if (!a.actor().isFainted()) actor.startBob(0); }));
        } else if (attack) {
            seq.getChildren().addAll(
                    run(() -> actor.showAction(true)),
                    pause(220),
                    projectile(actor, target, skill.getElement()),
                    results,
                    pause(160),
                    run(() -> actor.showAction(false)));
        } else {
            // 회복·방어: 제자리에서 동세
            seq.getChildren().addAll(
                    run(() -> actor.showAction(true)),
                    glow(actor, skill instanceof HealSkill ? Ui.MINT : Ui.MP),
                    results,
                    pause(200),
                    run(() -> actor.showAction(false)));
        }
        return seq;
    }

    private Animation effectsAnim(List<BattleEvent> effects) {
        SequentialTransition seq = new SequentialTransition();
        for (BattleEvent e : effects) {
            if (e instanceof BattleEvent.Damage) seq.getChildren().add(damageAnim((BattleEvent.Damage) e));
            else if (e instanceof BattleEvent.Heal) seq.getChildren().add(healAnim((BattleEvent.Heal) e));
            else if (e instanceof BattleEvent.Guard) seq.getChildren().add(guardAnim((BattleEvent.Guard) e));
            else if (e instanceof BattleEvent.Faint) seq.getChildren().add(faintAnim((BattleEvent.Faint) e));
        }
        if (seq.getChildren().isEmpty()) seq.getChildren().add(pause(1));
        return seq;
    }

    private Animation damageAnim(BattleEvent.Damage d) {
        UnitView v = views.get(d.target());
        ParallelTransition par = new ParallelTransition();
        par.getChildren().add(run(() -> {
            int[] s = shown.get(d.target());
            s[0] = Math.max(0, s[0] - d.amount());
            if (v != null && v.plateHp != null) v.plateHp.set(s[0], d.target().getMaxHp(), true);
            if (d.target() instanceof Hero) updateStatus((Hero) d.target(), true);
        }));
        if (v == null) return par;
        if (d.amount() == 0) {
            // 완전 방어: 피해 숫자 대신 '완전 방어!' (흔들림·깜빡임 없음)
            par.getChildren().add(popup(v, "완전 방어!", Ui.MP, null, null));
            return new SequentialTransition(par, pause(260));
        }
        if (d.multiplier() >= 1.5) par.getChildren().add(flash(0.55));
        par.getChildren().add(shake(v.body));
        par.getChildren().add(blink(v.idle));
        String sub = d.multiplier() != 1.0 ? Element.describe(d.multiplier()) : (d.guarded() ? "방어" : null);
        Color subColor = d.multiplier() > 1.0 ? Ui.MINT : Ui.LAVENDER;
        par.getChildren().add(popup(v, String.valueOf(d.amount()), Ui.PINK, sub, subColor));
        return new SequentialTransition(par, pause(260));
    }

    private Animation healAnim(BattleEvent.Heal h) {
        UnitView v = views.get(h.target());
        ParallelTransition par = new ParallelTransition(run(() -> {
            int[] s = shown.get(h.target());
            s[0] = Math.min(h.target().getMaxHp(), s[0] + h.amount());
            if (h.target() instanceof Hero) updateStatus((Hero) h.target(), true);
        }));
        if (v != null) {
            par.getChildren().add(glow(v, Ui.MINT));
            par.getChildren().add(popup(v, "+" + h.amount(), Ui.MINT, "회복", Ui.TEXT));
        }
        return par;
    }

    private Animation guardAnim(BattleEvent.Guard g) {
        UnitView v = views.get(g.target());
        if (v == null) return pause(1);
        Circle shield = new Circle(v.cx, v.bottom - v.height() / 2, v.height() * 0.55);
        shield.setFill(Color.web("#34B8FF", 0.12));
        shield.setStroke(Ui.MP);
        shield.setStrokeWidth(4);
        shield.getStrokeDashArray().addAll(10.0, 6.0);
        shield.setOpacity(0);
        FadeTransition in = new FadeTransition(Duration.millis(180), shield);
        in.setToValue(1);
        FadeTransition out = new FadeTransition(Duration.millis(300), shield);
        out.setDelay(Duration.millis(300));
        out.setToValue(0);
        return new ParallelTransition(
                new SequentialTransition(run(() -> fx.getChildren().add(shield)), in, out, run(() -> fx.getChildren().remove(shield))),
                popup(v, "방어!", Ui.MP, null, null));
    }

    private Animation faintAnim(BattleEvent.Faint f) {
        UnitView v = views.get(f.unit());
        SequentialTransition seq = new SequentialTransition(run(() -> message.setText(f.describe())));
        if (v == null) return seq;
        boolean enemy = !f.unit().isHero();
        Timeline fall = new Timeline(
                new KeyFrame(Duration.ZERO, e -> v.stopBob()),
                new KeyFrame(Duration.millis(480),
                        new KeyValue(v.root.rotateProperty(), enemy ? 78 : -78, Interpolator.EASE_IN),
                        new KeyValue(v.root.translateYProperty(), v.root.getTranslateY() - v.height() * 0.05, Interpolator.EASE_IN),
                        new KeyValue(v.root.opacityProperty(), enemy ? 0.0 : 0.35, Interpolator.EASE_IN)));
        seq.getChildren().addAll(fall, run(() -> {
            if (v.plate != null) v.plate.setOpacity(0.35);
            if (!enemy) v.idle.setEffect(new ColorAdjust(0, -1, -0.2, 0));
        }), pause(380));
        return seq;
    }

    // ── 연출 부품 ──

    private static Animation run(Runnable r) {
        return new Timeline(new KeyFrame(Duration.millis(1), e -> r.run()));
    }

    private static Animation pause(double ms) {
        return new PauseTransition(Duration.millis(ms));
    }

    private static Animation tween(Node n, double ms, double x, double y, Interpolator interp) {
        TranslateTransition t = new TranslateTransition(Duration.millis(ms), n);
        t.setToX(x);
        t.setToY(y);
        t.setInterpolator(interp);
        return t;
    }

    /** 포물선 도약: x 는 일정하게, y 는 위로 솟았다 내려옴 */
    private static Animation leap(Node n, double ms, double toX, double toY, double arc) {
        return new Timeline(
                new KeyFrame(Duration.millis(ms / 2),
                        new KeyValue(n.translateYProperty(), Math.min(toY, 0) + arc, Interpolator.EASE_OUT)),
                new KeyFrame(Duration.millis(ms),
                        new KeyValue(n.translateXProperty(), toX, Interpolator.EASE_BOTH),
                        new KeyValue(n.translateYProperty(), toY, Interpolator.EASE_IN)));
    }

    private static Animation shake(Node n) {
        return new Timeline(
                new KeyFrame(Duration.millis(50), new KeyValue(n.translateXProperty(), -12)),
                new KeyFrame(Duration.millis(110), new KeyValue(n.translateXProperty(), 9)),
                new KeyFrame(Duration.millis(170), new KeyValue(n.translateXProperty(), -6)),
                new KeyFrame(Duration.millis(230), new KeyValue(n.translateXProperty(), 0)));
    }

    private static Animation blink(Node n) {
        return new Timeline(
                new KeyFrame(Duration.millis(60), new KeyValue(n.opacityProperty(), 0.25)),
                new KeyFrame(Duration.millis(120), new KeyValue(n.opacityProperty(), 1)),
                new KeyFrame(Duration.millis(180), new KeyValue(n.opacityProperty(), 0.25)),
                new KeyFrame(Duration.millis(240), new KeyValue(n.opacityProperty(), 1)));
    }

    private Animation flash(double strength) {
        Rectangle r = new Rectangle(W, H, Color.WHITE);
        r.setOpacity(0);
        return new SequentialTransition(
                run(() -> fx.getChildren().add(r)),
                new Timeline(
                        new KeyFrame(Duration.millis(40), new KeyValue(r.opacityProperty(), strength)),
                        new KeyFrame(Duration.millis(240), new KeyValue(r.opacityProperty(), 0, Interpolator.EASE_OUT))),
                run(() -> fx.getChildren().remove(r)));
    }

    /** 대상 머리 위로 떠오르는 숫자 */
    private Animation popup(UnitView v, String main, Color color, String sub, Color subColor) {
        VBox box = new VBox(2);
        box.setAlignment(Pos.CENTER);
        Label big = Ui.label(main, Ui.pixel(main.length() > 4 ? 18 : 30), color);
        big.setEffect(Ui.hardShadow(3));
        box.getChildren().add(big);
        if (sub != null) box.getChildren().add(Ui.shadowed(sub, Ui.bodyBold(14), subColor, 2));
        box.setPrefWidth(220);
        box.relocate(v.cx - 110, v.top() + v.height() * 0.1);
        box.setOpacity(0);
        box.setScaleX(1.6);
        box.setScaleY(1.6);
        return new SequentialTransition(
                run(() -> fx.getChildren().add(box)),
                new Timeline(
                        new KeyFrame(Duration.millis(120),
                                new KeyValue(box.opacityProperty(), 1),
                                new KeyValue(box.scaleXProperty(), 1, Interpolator.EASE_OUT),
                                new KeyValue(box.scaleYProperty(), 1, Interpolator.EASE_OUT)),
                        new KeyFrame(Duration.millis(700),
                                new KeyValue(box.translateYProperty(), -44, Interpolator.EASE_OUT),
                                new KeyValue(box.opacityProperty(), 1)),
                        new KeyFrame(Duration.millis(950),
                                new KeyValue(box.translateYProperty(), -54),
                                new KeyValue(box.opacityProperty(), 0))),
                run(() -> fx.getChildren().remove(box)));
    }

    /** 원거리 공격: 속성 색 구슬이 대상에게 날아간다 */
    private Animation projectile(UnitView from, UnitView to, Element element) {
        Color c = element == null ? Ui.TEXT : Ui.elementColor(element);
        Circle orb = new Circle(9, c);
        orb.setEffect(new DropShadow(BlurType.GAUSSIAN, c, 18, 0.5, 0, 0));
        double sx = from.cx + (from.unit.isHero() ? from.width() * 0.45 : -from.width() * 0.45);
        double sy = from.bottom - from.height() * 0.55;
        double ex = to.cx;
        double ey = to.bottom - to.height() * 0.5;
        orb.setCenterX(sx);
        orb.setCenterY(sy);
        return new SequentialTransition(
                run(() -> fx.getChildren().add(orb)),
                new Timeline(new KeyFrame(Duration.millis(320),
                        new KeyValue(orb.centerXProperty(), ex, Interpolator.EASE_IN),
                        new KeyValue(orb.centerYProperty(), ey, Interpolator.EASE_IN))),
                run(() -> fx.getChildren().remove(orb)));
    }

    private Animation glow(UnitView v, Color color) {
        DropShadow g = new DropShadow(BlurType.GAUSSIAN, color, 0, 0.6, 0, 0);
        return new SequentialTransition(
                run(() -> v.body.setEffect(g)),
                new Timeline(
                        new KeyFrame(Duration.millis(220), new KeyValue(g.radiusProperty(), 28)),
                        new KeyFrame(Duration.millis(520), new KeyValue(g.radiusProperty(), 0))),
                run(() -> v.body.setEffect(null)));
    }

    /** 스킬 이름 배너 (상단 중앙) */
    private Animation skillBanner(String name) {
        Node b = banner("SKILL", name + "!", false);
        b.setOpacity(0);
        return new SequentialTransition(
                run(() -> fx.getChildren().add(b)),
                new Timeline(
                        new KeyFrame(Duration.millis(140), new KeyValue(b.opacityProperty(), 1)),
                        new KeyFrame(Duration.millis(560), new KeyValue(b.opacityProperty(), 1)),
                        new KeyFrame(Duration.millis(700), new KeyValue(b.opacityProperty(), 0))),
                run(() -> fx.getChildren().remove(b)));
    }

    private Node banner(String label, String text, boolean pinkWindow) {
        HBox b = new HBox(12, Ui.shadowed(label, Ui.pixel(12), Ui.PINK, 2), Ui.shadowed(text, Ui.title(32), Ui.TEXT, 3));
        b.setAlignment(Pos.CENTER);
        b.setPadding(new Insets(10, 24, 10, 24));
        b.getStyleClass().add("win-pink");
        b.setMinWidth(Region.USE_PREF_SIZE);
        StackPane wrap = new StackPane(b);
        wrap.setPrefWidth(W);
        StackPane.setAlignment(b, Pos.CENTER);
        b.setMaxWidth(Region.USE_PREF_SIZE);
        wrap.relocate(0, 96);
        wrap.setMouseTransparent(true);
        return wrap;
    }

    private Animation bannerAnim(Node banner, double holdMs) {
        banner.setOpacity(0);
        return new SequentialTransition(
                run(() -> fx.getChildren().add(banner)),
                new Timeline(
                        new KeyFrame(Duration.millis(200), new KeyValue(banner.opacityProperty(), 1)),
                        new KeyFrame(Duration.millis(200 + holdMs), new KeyValue(banner.opacityProperty(), 1)),
                        new KeyFrame(Duration.millis(400 + holdMs), new KeyValue(banner.opacityProperty(), 0))),
                run(() -> fx.getChildren().remove(banner)));
    }

    // ───────────────────────── 라운드 이후 ─────────────────────────

    private void afterRound() {
        syncShown();
        refreshStatusLabels();
        if (battle.isVictory()) {
            phase = Phase.OVER;
            game.recordBattleEnd();
            Node b = banner("STAGE " + game.getStage(), "VICTORY!", true);
            Animation a = bannerAnim(b, 900);
            a.setOnFinished(e -> app.show(new RewardScreen(app, game.healAfterVictory())));
            a.play();
            return;
        }
        if (battle.isDefeat()) {
            phase = Phase.OVER;
            game.recordBattleEnd();
            Node b = banner("PARTY", "전멸했습니다…", true);
            Animation a = bannerAnim(b, 1000);
            a.setOnFinished(e -> app.show(new GameOverScreen(app)));
            a.play();
            return;
        }
        swapSlots = new ArrayList<>(party.slotsNeedingSwap());
        nextSwapOrRound();
    }

    private void nextSwapOrRound() {
        if (!swapSlots.isEmpty()) {
            int slot = swapSlots.remove(0);
            phase = Phase.SWAP;
            SwapOverlay swap = new SwapOverlay(party, slot, battle.getEnemiesAlive(), chosen -> {
                party.swapIn(slot, chosen);
                overlay.getChildren().clear();
                nextSwapOrRound();
            });
            overlay.getChildren().setAll(swap);
            message.setText(Josa.iGa(party.getActive(slot).getName()) + " 쓰러졌습니다 · 교체할 동료를 고르세요");
            return;
        }
        rebuild();
        beginRound();
    }

    /** 교체 후 배치·상태 창 다시 그리기 */
    private void rebuild() {
        clearTargetMarks();
        if (choosingTag != null) fx.getChildren().remove(choosingTag);
        syncShown();
        layoutUnits();
        buildStatus();
    }

    // ───────────────────────── 로그 ─────────────────────────

    private void toggleLog() {
        if (logWin != null) {
            overlay.getChildren().remove(logWin);
            logWin = null;
            return;
        }
        StackPane win = Ui.window(620, 420);
        VBox lines = new VBox(4);
        for (String s : battle.getLog()) {
            Label l = Ui.label(s, Ui.body(12), s.startsWith("──") ? Ui.MINT : Ui.TEXT);
            l.setWrapText(true);
            l.setMaxWidth(540);
            lines.getChildren().add(l);
        }
        if (battle.getLog().isEmpty()) lines.getChildren().add(Ui.label("아직 기록이 없어요", Ui.body(12), Ui.LAVENDER));
        ScrollPane scroll = new ScrollPane(lines);
        scroll.setFitToWidth(true);
        scroll.setPrefSize(570, 330);
        scroll.setVvalue(1.0);
        VBox box = new VBox(10, Ui.shadowed("전투 기록 · LOG", Ui.title(24), Ui.TEXT, 2), scroll,
                Ui.label("L / Esc 로 닫기", Ui.body(11), Ui.LAVENDER));
        box.setPadding(new Insets(18, 22, 16, 22));
        win.getChildren().add(box);
        win.setOnMouseClicked(e -> toggleLog());
        logWin = win;
        overlay.getChildren().add(Ui.at(win, 330, 120));
        scroll.layout();
        scroll.setVvalue(1.0);
    }

    // ───────────────────────── 키 입력 ─────────────────────────

    @Override
    public void onKey(KeyEvent e) {
        KeyCode k = e.getCode();
        if (k == KeyCode.L || (logWin != null && k == KeyCode.ESCAPE)) {
            toggleLog();
            return;
        }
        if (logWin != null) return;
        if (!overlay.getChildren().isEmpty() && overlay.getChildren().get(0) instanceof SwapOverlay) {
            ((SwapOverlay) overlay.getChildren().get(0)).onKey(e);
            return;
        }
        if (k == KeyCode.F) {   // 2배속 토글 (상단 '속도' 버튼과 같음)
            toggleSpeed();
            return;
        }
        switch (phase) {
            case COMMAND:
                if (k == KeyCode.UP) commandMenu.move(-1);
                else if (k == KeyCode.DOWN) commandMenu.move(1);
                else if (k == KeyCode.ENTER || k == KeyCode.SPACE) commandMenu.activate();
                else if (k == KeyCode.ESCAPE) back();
                break;
            case SKILL:
                if (k == KeyCode.UP) skillMenu.move(-1);
                else if (k == KeyCode.DOWN) skillMenu.move(1);
                else if (k == KeyCode.ENTER || k == KeyCode.SPACE) skillMenu.activate();
                else if (k == KeyCode.ESCAPE) back();
                break;
            case TARGET:
                if (k == KeyCode.LEFT || k == KeyCode.UP) {
                    targetIndex = (targetIndex + targets.size() - 1) % targets.size();
                    showTargetMarks();
                } else if (k == KeyCode.RIGHT || k == KeyCode.DOWN) {
                    targetIndex = (targetIndex + 1) % targets.size();
                    showTargetMarks();
                } else if (k == KeyCode.ENTER || k == KeyCode.SPACE) {
                    confirmTarget();
                } else if (k == KeyCode.ESCAPE) {
                    back();
                }
                break;
            default:
                break;
        }
    }
}
