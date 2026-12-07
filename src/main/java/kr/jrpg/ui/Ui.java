package kr.jrpg.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.BlurType;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import kr.jrpg.type.Element;
import kr.jrpg.unit.EnemyType;
import kr.jrpg.unit.Enemy;
import kr.jrpg.unit.Hero;
import kr.jrpg.unit.Unit;

/** 색·폰트·공통 위젯 모음 (디자인 시안 v2 토큰) */
public final class Ui {
    private Ui() {}

    // ── 색 ──
    public static final Color TEXT = Color.web("#F4F1FF");
    public static final Color MUTED = Color.web("#A9ABE8");
    public static final Color PINK = Color.web("#FF9ED2");
    public static final Color MINT = Color.web("#6EF0D2");
    public static final Color LAVENDER = Color.web("#C9CCFF");
    public static final Color SELECT = Color.web("#6C63D9");
    public static final Color DARK = Color.web("#1B1946");
    public static final Color SHADOW = Color.web("#14123A");
    public static final Color HP = Color.web("#FF6F91");
    public static final Color MP = Color.web("#34B8FF");

    public static Color elementColor(Element e) {
        switch (e) {
            case FIRE: return Color.web("#FF5A5A");
            case WATER: return Color.web("#34B8FF");
            case WOOD: return Color.web("#6EE7A8");
            case METAL: return Color.web("#E5E7EB");
            default: return Color.web("#D9A066");
        }
    }

    // ── 폰트 ──
    public static Font title(double size) { return Font.font("Do Hyeon", size); }
    public static Font pixel(double size) { return Font.font("Press Start 2P", size); }
    public static Font silk(double size) { return Font.font("Silkscreen", FontWeight.BOLD, size); }
    public static Font body(double size) { return Font.font("Galmuri11", size); }
    public static Font bodyBold(double size) { return Font.font("Galmuri11", FontWeight.BOLD, size); }

    /** 오른쪽 아래로 떨어지는 도트풍 하드 그림자 */
    public static DropShadow hardShadow(double offset) {
        return new DropShadow(BlurType.ONE_PASS_BOX, SHADOW, 0, 0, offset, offset);
    }

    public static Label label(String text, Font font, Color color) {
        Label l = new Label(text);
        l.setFont(font);
        l.setTextFill(color);
        return l;
    }

    /** 그림자 있는 글자 (제목·이름) */
    public static Label shadowed(String text, Font font, Color color, double offset) {
        Label l = label(text, font, color);
        l.setEffect(hardShadow(offset));
        return l;
    }

    /** 테두리 창 */
    public static StackPane window(double w, double h) {
        return window(w, h, false);
    }

    public static StackPane window(double w, double h, boolean pink) {
        StackPane p = new StackPane();
        p.getStyleClass().add(pink ? "win-pink" : "win");
        p.setPrefSize(w, h);
        p.setMinSize(w, h);
        p.setMaxSize(w, h);
        return p;
    }

    /** 색 배경 작은 태그 */
    public static Label tag(String text, Color bg, Color fg, Font font) {
        Label l = label(text, font, fg);
        l.getStyleClass().add("tag");
        l.setStyle("-fx-background-color: " + web(bg) + ";");
        return l;
    }

    /** 속성 칩 (화/수/목/금/토) */
    public static Label elementChip(Element e) {
        Label l = tag(e.getLabel(), elementColor(e), e == Element.METAL || e == Element.WOOD ? DARK : Color.WHITE, bodyBold(11));
        l.setMinWidth(26);
        l.setAlignment(Pos.CENTER);
        return l;
    }

    /** 테두리만 있는 칩 (ORDER 표시 등) */
    public static Label outlineChip(String text, Color border) {
        Label l = label(text, body(12), TEXT);
        l.setPadding(new Insets(4, 9, 4, 9));
        l.setStyle("-fx-background-color: #2B2B6E; -fx-border-color: " + web(border) + "; -fx-border-width: 2;");
        return l;
    }

    public static Button primaryButton(String text, double w, double h) {
        Button b = new Button();
        b.getStyleClass().addAll("btn", "btn-primary");
        b.setGraphic(label(text, title(22), DARK));
        b.setPrefSize(w, h);
        b.setFocusTraversable(false);
        return b;
    }

    public static Button secondaryButton(String text, double w, double h) {
        Button b = new Button();
        b.getStyleClass().addAll("btn", "btn-secondary");
        b.setGraphic(label(text, title(20), TEXT));
        b.setPrefSize(w, h);
        b.setFocusTraversable(false);
        return b;
    }

    // ── 스프라이트 ──

    /** 도트 스프라이트 (보간 없이 확대). flip=true 면 좌우 반전 */
    public static ImageView sprite(String key, double scale, boolean flip) {
        ImageView v = new ImageView(Assets.sprite(key));
        v.setSmooth(false);
        v.setFitWidth(v.getImage().getWidth() * scale);
        v.setFitHeight(v.getImage().getHeight() * scale);
        if (flip) v.setScaleX(-1);
        return v;
    }

    public static ImageView heroSprite(Hero hero, double scale) {
        return sprite(hero.getSpriteKey(), scale, false);
    }

    /** 적 종류 → 스프라이트 키 */
    public static String enemySpriteKey(EnemyType type) {
        switch (type) {
            case SLIME: case FIRE_SLIME: case MUD_SLIME: return "slime";
            default: return "goblin";
        }
    }

    /** 적 종류별 색 변형 (같은 스프라이트를 색만 바꿔 재사용) */
    public static ColorAdjust enemyTint(EnemyType type) {
        switch (type) {
            case FIRE_SLIME: return new ColorAdjust(0.62, 0.1, 0, 0.1);   // 파랑 → 주황
            case MUD_SLIME: return new ColorAdjust(0.75, -0.35, -0.1, 0);  // 파랑 → 갈색
            case FOREST_GOBLIN: return new ColorAdjust(-0.12, 0.2, 0, 0);  // 초록 강조
            case GOBLIN_CHIEF: return new ColorAdjust(0.55, 0.25, -0.05, 0.15); // 붉은 갑옷
            default: return null;
        }
    }

    /** 적 원본 스프라이트(고블린·슬라임)는 오른쪽을 보고 있어서, 오른쪽 진영에서는 반전해 왼쪽(영웅)을 보게 한다 */
    public static ImageView enemySprite(Enemy enemy, double scale) {
        ImageView v = sprite(enemySpriteKey(enemy.getType()), scale, true);
        ColorAdjust tint = enemyTint(enemy.getType());
        if (tint != null) v.setEffect(tint);
        return v;
    }

    public static double spriteScale(Unit unit) {
        if (unit instanceof Enemy) return ((Enemy) unit).getType().isBoss() ? 2.6 : 2.0;
        return 2.0;
    }

    // ── 배치 도우미 ──
    public static <T extends Node> T at(T node, double x, double y) {
        node.relocate(x, y);
        return node;
    }

    public static Region spacer(double w, double h) {
        Region r = new Region();
        r.setMinSize(w, h);
        r.setPrefSize(w, h);
        return r;
    }

    public static String web(Color c) {
        return String.format("#%02X%02X%02X", (int) (c.getRed() * 255), (int) (c.getGreen() * 255), (int) (c.getBlue() * 255));
    }
}
