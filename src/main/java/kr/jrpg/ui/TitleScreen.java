package kr.jrpg.ui;

import javafx.animation.FadeTransition;
import javafx.animation.Animation;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;
import kr.jrpg.game.RecordStore;

/** W1 타이틀: 새 게임 / 게임 방법 / 종료 */
public class TitleScreen extends Screen {
    private final MenuList menu = new MenuList(Ui.title(22), 40);
    private StackPane howTo;

    public TitleScreen(App app) {
        super(app);
        addBackground(0);

        Label sub = Ui.shadowed("ENDLESS 2VS2 RPG", Ui.silk(20), Ui.MINT, 2);
        Label title = Ui.label("바톤 원정대", Ui.title(112), Ui.TEXT);
        title.setEffect(Ui.hardShadow(7));
        Label gaje = Ui.shadowed("(가제)", Ui.body(12), Ui.TEXT, 1);
        VBox head = new VBox(4, sub, title, gaje);
        head.setAlignment(Pos.CENTER);
        head.setPrefWidth(W);
        getChildren().add(Ui.at(head, 0, 104));

        StackPane win = Ui.window(318, 170);
        menu.addItem("새 게임", null, true)
                .addItem("게임 방법", null, true)
                .addItem("종료", null, true);
        menu.setPadding(new Insets(16, 14, 14, 14));
        menu.setOnActivate(this::choose);
        win.getChildren().add(menu);
        getChildren().add(Ui.at(win, 481, 432));

        int best = RecordStore.getBestStage();
        HBox bestBox = new HBox(10,
                Ui.shadowed("BEST", Ui.silk(14), Ui.PINK, 2),
                Ui.shadowed(best > 0 ? String.format("STAGE %02d", best) : "STAGE --", Ui.silk(14), Ui.TEXT, 2));
        bestBox.setAlignment(Pos.CENTER);
        bestBox.setPrefWidth(W);
        getChildren().add(Ui.at(bestBox, 0, 614));

        Label press = Ui.shadowed("PRESS ENTER", Ui.silk(14), Ui.LAVENDER, 2);
        press.setPrefWidth(W);
        press.setAlignment(Pos.CENTER);
        getChildren().add(Ui.at(press, 0, 668));
        FadeTransition blink = new FadeTransition(Duration.millis(700), press);
        blink.setFromValue(1);
        blink.setToValue(0.15);
        blink.setAutoReverse(true);
        blink.setCycleCount(Animation.INDEFINITE);
        blink.play();

        TranslateTransition bob = new TranslateTransition(Duration.millis(1400), title);
        bob.setByY(-6);
        bob.setAutoReverse(true);
        bob.setCycleCount(Animation.INDEFINITE);
        bob.play();
    }

    private void choose(int index) {
        switch (index) {
            case 0: app.newGame(); app.show(new SelectScreen(app)); break;
            case 1: showHowTo(); break;
            default: Platform.exit();
        }
    }

    private void showHowTo() {
        if (howTo != null) return;
        StackPane win = Ui.window(720, 470, true);
        VBox box = new VBox(10);
        box.setPadding(new Insets(26, 34, 26, 34));
        box.getChildren().add(Ui.shadowed("HOW TO PLAY", Ui.silk(14), Ui.PINK, 2));
        box.getChildren().add(Ui.shadowed("게임 방법", Ui.title(34), Ui.TEXT, 3));
        String[] lines = {
                "1. 6개 직업 중 3명을 골라 원정을 떠납니다. 앞의 2명이 출전, 나머지는 대기합니다.",
                "2. 전투는 항상 2대2. 라운드마다 출전 2명의 행동(공격·스킬·방어)과 대상을 고릅니다.",
                "3. 결정이 끝나면 출전 4명이 속도가 빠른 순서대로 행동합니다.",
                "4. 속성 상성: 목 → 토 → 수 → 화 → 금 → 목 방향으로 2배 피해를 줍니다.",
                "5. 출전 동료가 쓰러지면 라운드가 끝난 뒤 대기 동료와 교체합니다.",
                "6. 이기면 아이템 3개 중 1개를 골라 파티를 키웁니다 (영입·강화·부활·회복).",
                "7. 전원이 쓰러질 때까지 스테이지는 끝없이 이어집니다. 5스테이지마다 보스!",
        };
        for (String s : lines) {
            Label l = Ui.label(s, Ui.body(13), Ui.TEXT);
            l.setWrapText(true);
            l.setMaxWidth(640);
            box.getChildren().add(l);
        }
        Label keys = Ui.label("조작: 방향키·Enter·Esc 또는 마우스  /  F11 전체 화면", Ui.body(12), Ui.MINT);
        keys.setPadding(new Insets(8, 0, 0, 0));
        Label close = Ui.label("Esc / 클릭으로 닫기", Ui.body(11), Ui.LAVENDER);
        close.setTextAlignment(TextAlignment.RIGHT);
        box.getChildren().addAll(keys, close);
        win.getChildren().add(box);

        StackPane dim = new StackPane(win);
        dim.setPrefSize(W, H);
        dim.setStyle("-fx-background-color: rgba(13,11,38,0.6);");
        dim.setOnMouseClicked(e -> closeHowTo());
        howTo = dim;
        getChildren().add(dim);
    }

    private void closeHowTo() {
        getChildren().remove(howTo);
        howTo = null;
    }

    @Override
    public void onKey(KeyEvent e) {
        if (howTo != null) {
            if (e.getCode() == KeyCode.ESCAPE || e.getCode() == KeyCode.ENTER) closeHowTo();
            return;
        }
        switch (e.getCode()) {
            case UP: menu.move(-1); break;
            case DOWN: menu.move(1); break;
            case ENTER: case SPACE: menu.activate(); break;
            default: break;
        }
    }
}
