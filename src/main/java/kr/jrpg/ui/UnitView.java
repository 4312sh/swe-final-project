package kr.jrpg.ui;

import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.TranslateTransition;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.control.Label;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import kr.jrpg.unit.Enemy;
import kr.jrpg.unit.Hero;
import kr.jrpg.unit.Unit;

/**
 * 전장 위의 유닛 1명 그림.
 *   root (발 위치 cx, bottom 에 놓임 · 도약/돌진은 root 를 움직임)
 *    └ body (제자리 숨쉬기 bob)
 *        ├ idle  기본 스프라이트
 *        └ act   시그니처 동세 스프라이트 (영웅만)
 */
public class UnitView {
    public final Unit unit;
    public final Group root = new Group();
    public final Group body = new Group();
    public final ImageView idle;
    public final ImageView act;
    public final double cx;
    public final double bottom;
    public final double scale;
    /** 적 이름표 (영웅은 null) */
    public Pane plate;
    public Gauge plateHp;
    /** 영웅 발밑 이름 (적은 null) */
    public Label nameLabel;
    private Animation bob;

    public UnitView(Unit unit, double cx, double bottom, double scale) {
        this.unit = unit;
        this.cx = cx;
        this.bottom = bottom;
        this.scale = scale;

        if (unit instanceof Hero) {
            Hero h = (Hero) unit;
            // 원본 스프라이트는 왼쪽을 보고 있어서, 왼쪽 진영의 영웅은 반전해 오른쪽(적)을 보게 한다
            idle = Ui.sprite(h.getSpriteKey(), scale, true);
            act = Ui.sprite(h.getSpriteKey() + "_act", scale, true);
            act.setVisible(false);
        } else {
            idle = Ui.enemySprite((Enemy) unit, scale);
            act = null;
        }
        place(idle);
        body.getChildren().add(idle);
        if (act != null) {
            place(act);
            body.getChildren().add(act);
        }
        root.getChildren().add(body);
        root.setLayoutX(cx);
        root.setLayoutY(bottom);
    }

    /** 스프라이트를 (발 중앙 = 0,0) 기준으로 놓는다 */
    private static void place(ImageView v) {
        v.setLayoutX(-v.getFitWidth() / 2);
        v.setLayoutY(-v.getFitHeight());
    }

    public double width() { return idle.getFitWidth(); }
    public double height() { return idle.getFitHeight(); }
    public double top() { return bottom - height(); }

    public void startBob(double delayMs) {
        bob = new TranslateTransition(Duration.millis(620), body);
        ((TranslateTransition) bob).setByY(-4);
        ((TranslateTransition) bob).setInterpolator(Interpolator.EASE_BOTH);
        bob.setAutoReverse(true);
        bob.setCycleCount(Animation.INDEFINITE);
        bob.setDelay(Duration.millis(delayMs));
        bob.play();
    }

    public void stopBob() {
        if (bob != null) bob.stop();
        body.setTranslateY(0);
    }

    /** true = 동세 스프라이트, false = 기본 스프라이트 */
    public void showAction(boolean on) {
        if (act == null) return;
        act.setVisible(on);
        idle.setVisible(!on);
    }

    /** 쓰러진 모습 (회색·반투명) */
    public void showFainted() {
        stopBob();
        root.setOpacity(0.35);
        idle.setEffect(new ColorAdjust(0, -1, -0.2, 0));
    }

    /** 적 이름표: 이름 + 속성 칩 + HP 막대 */
    public Pane buildPlate() {
        HBox top = new HBox(8, Ui.shadowed(unit.getName(), Ui.title(18), Ui.TEXT, 2), Ui.elementChip(unit.getDefElement()));
        top.setAlignment(Pos.CENTER_LEFT);
        plateHp = new Gauge(146, 12, Ui.HP);
        VBox box = new VBox(5, top, plateHp);
        box.setStyle("-fx-background-color: #1B1946; -fx-border-color: #C9CCFF; -fx-border-width: 2; -fx-padding: 5 7 6 7;");
        plate = box;
        return box;
    }
}
