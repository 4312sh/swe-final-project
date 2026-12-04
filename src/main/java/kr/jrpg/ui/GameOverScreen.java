package kr.jrpg.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;
import kr.jrpg.game.Game;
import kr.jrpg.game.RecordStore;
import kr.jrpg.unit.Hero;

/** W6 게임 오버: 도달 스테이지 · 기록 · 최종 파티 */
public class GameOverScreen extends Screen {
    private final Button retry = Ui.primaryButton("다시 도전  ▶", 226, 54);
    private final Button toTitle = Ui.secondaryButton("타이틀로", 226, 54);
    private boolean retryFocused = true;

    public GameOverScreen(App app) {
        super(app);
        Game game = app.getGame();
        boolean newRecord = RecordStore.submit(game.getStage());
        addBackground(0.85);

        Label over = Ui.label("GAME OVER", Ui.pixel(58), Ui.PINK);
        over.setEffect(Ui.hardShadow(6));
        VBox head = new VBox(16, over, Ui.shadowed("스테이지 " + game.getStage() + " 도달", Ui.title(40), Ui.TEXT, 3));
        head.setAlignment(Pos.CENTER);
        if (newRecord) head.getChildren().add(Ui.tag("NEW RECORD!", Ui.PINK, Ui.DARK, Ui.silk(12)));
        else head.getChildren().add(Ui.label("최고 기록  STAGE " + RecordStore.getBestStage(), Ui.silk(12), Ui.LAVENDER));
        head.setPrefWidth(W);
        getChildren().add(Ui.at(head, 0, 104));

        StackPane panel = Ui.window(716, 214);
        HBox stats = new HBox(stat("처치한 적", game.getEnemiesDefeated()), stat("진행한 라운드", game.getRoundsPlayed()),
                stat("영입한 동료", game.getRecruited()));
        stats.setAlignment(Pos.CENTER);
        FlowPane party = new FlowPane(10, 8);
        for (Hero h : game.getParty().getMembers()) {
            String up = h.getUpgradeSummary();
            HBox chip = new HBox(8, Ui.label(h.getName() + (up.isEmpty() ? "" : " · " + up), Ui.bodyBold(12), Ui.TEXT),
                    Ui.elementChip(h.getDefElement()));
            chip.setAlignment(Pos.CENTER_LEFT);
            chip.setPadding(new Insets(5, 9, 5, 9));
            chip.setStyle("-fx-background-color: #1B1946; -fx-border-color: #C9CCFF; -fx-border-width: 2;");
            party.getChildren().add(chip);
        }
        Line divider = new Line(0, 0, 650, 0);
        divider.setStroke(Color.web("#8A8FE0"));
        divider.setStrokeWidth(2);
        VBox box = new VBox(12, stats, divider, Ui.shadowed("최종 파티", Ui.title(18), Ui.TEXT, 2), party);
        box.setPadding(new Insets(18, 28, 18, 28));
        panel.getChildren().add(box);
        getChildren().add(Ui.at(panel, 282, 324));

        retry.setOnAction(e -> retry());
        toTitle.setOnAction(e -> app.show(new TitleScreen(app)));
        HBox buttons = new HBox(24, retry, toTitle);
        buttons.setAlignment(Pos.CENTER);
        buttons.setPrefWidth(W);
        getChildren().add(Ui.at(buttons, 0, 576));
        retry.setOnMouseEntered(e -> focus(true));
        toTitle.setOnMouseEntered(e -> focus(false));
    }

    private static VBox stat(String label, int value) {
        VBox v = new VBox(4, Ui.label(label, Ui.bodyBold(13), Ui.LAVENDER), Ui.shadowed(String.valueOf(value), Ui.pixel(26), Ui.PINK, 3));
        v.setAlignment(Pos.CENTER);
        v.setPrefWidth(220);
        return v;
    }

    private void focus(boolean onRetry) {
        retryFocused = onRetry;
        retry.setOpacity(onRetry ? 1 : 0.8);
        toTitle.setOpacity(onRetry ? 0.8 : 1);
    }

    private void retry() {
        app.newGame();
        app.show(new SelectScreen(app));
    }

    @Override
    public void onKey(KeyEvent e) {
        KeyCode k = e.getCode();
        if (k == KeyCode.LEFT || k == KeyCode.RIGHT) focus(!retryFocused);
        else if (k == KeyCode.ENTER || k == KeyCode.SPACE) {
            if (retryFocused) retry();
            else app.show(new TitleScreen(app));
        }
    }
}
