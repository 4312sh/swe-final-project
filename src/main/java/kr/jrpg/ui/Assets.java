package kr.jrpg.ui;

import javafx.scene.image.Image;
import javafx.scene.text.Font;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/** 이미지·폰트 로딩 (한 번 읽은 이미지는 캐시) */
public final class Assets {
    private static final Map<String, Image> CACHE = new HashMap<>();

    private Assets() {}

    /** 폰트는 앱 시작 시 한 번 등록해야 CSS 와 Font.font(...) 에서 이름으로 쓸 수 있다 */
    public static void loadFonts() {
        for (String f : new String[]{"DoHyeon-Regular.ttf", "PressStart2P-Regular.ttf", "Silkscreen-Regular.ttf",
                "Silkscreen-Bold.ttf", "Galmuri11.ttf", "Galmuri11-Bold.ttf"}) {
            try (InputStream in = Assets.class.getResourceAsStream("/fonts/" + f)) {
                if (in != null) Font.loadFont(in, 12);
            } catch (Exception e) {
                System.err.println("폰트 로딩 실패: " + f);
            }
        }
    }

    /** 스프라이트. 예) sprite("warrior_a"), sprite("warrior_a_act") */
    public static Image sprite(String key) {
        return image("/sprites/" + key + ".png");
    }

    public static Image background() {
        return image("/img/forest.png");
    }

    private static Image image(String path) {
        return CACHE.computeIfAbsent(path, p -> {
            InputStream in = Assets.class.getResourceAsStream(p);
            if (in == null) throw new IllegalStateException("리소스 없음: " + p);
            return new Image(in);
        });
    }
}
