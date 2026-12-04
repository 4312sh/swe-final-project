package kr.jrpg.ui;

import javafx.scene.effect.ColorAdjust;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

/**
 * 1280×720 고정 좌표로 그리는 화면의 공통 부모.
 * 모든 요소는 Ui.at(node, x, y) 로 절대 위치에 놓는다 (피그마 시안 좌표 그대로).
 */
public abstract class Screen extends Pane {
    public static final double W = 1280;
    public static final double H = 720;

    protected final App app;

    protected Screen(App app) {
        this.app = app;
        setPrefSize(W, H);
        setMinSize(W, H);
        setMaxSize(W, H);
        setClip(new Rectangle(W, H));
    }

    /** 숲 배경. dim 0 = 원본, 0.5 = 반쯤 어둡게 */
    protected void addBackground(double dim) {
        ImageView bg = new ImageView(Assets.background());
        bg.setFitWidth(W);
        bg.setFitHeight(H);
        bg.setSmooth(false);
        if (dim > 0) bg.setEffect(new ColorAdjust(0, -0.1 * dim, -0.45 * dim, 0));
        getChildren().add(bg);
        if (dim > 0) {
            Rectangle veil = new Rectangle(W, H, Color.web("#14123A"));
            veil.setOpacity(0.35 * dim);
            getChildren().add(veil);
        }
    }

    /** 키 입력 (App 이 현재 화면에 전달) */
    public void onKey(KeyEvent e) {}

    /** 화면이 보여진 직후 */
    public void onShown() {}
}
