package kr.jrpg.ui;

import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/** HP / MP 막대 (테두리 + 채움 + 윗줄 하이라이트) */
public class Gauge extends Pane {
    private final double width;
    private final double height;
    private final Rectangle fill;
    private final Rectangle shine;
    private Timeline anim;

    public Gauge(double width, double height, Color color) {
        this.width = width;
        this.height = height;
        Rectangle frame = new Rectangle(width, height, Ui.DARK);
        frame.setStroke(Ui.LAVENDER);
        frame.setStrokeWidth(2);
        frame.setStrokeType(javafx.scene.shape.StrokeType.INSIDE);
        fill = new Rectangle(2, 2, width - 4, height - 4);
        fill.setFill(color);
        shine = new Rectangle(2, 2, width - 4, Math.max(1, (height - 4) / 3));
        shine.setFill(Color.WHITE);
        shine.setOpacity(0.35);
        getChildren().addAll(frame, fill, shine);
        setPrefSize(width, height);
        setMinSize(width, height);
        setMaxSize(width, height);
    }

    public void set(int value, int max, boolean animate) {
        double w = max <= 0 ? 0 : (width - 4) * Math.max(0, Math.min(1, (double) value / max));
        if (anim != null) anim.stop();
        if (!animate) {
            fill.setWidth(w);
            shine.setWidth(w);
            return;
        }
        anim = new Timeline(new KeyFrame(Duration.millis(380),
                new KeyValue(fill.widthProperty(), w),
                new KeyValue(shine.widthProperty(), w)));
        anim.play();
    }

    public void setColor(Color color) {
        fill.setFill(color);
    }
}
