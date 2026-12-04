package kr.jrpg;

import kr.jrpg.ui.App;

/**
 * 진입점. JavaFX Application 을 상속하지 않은 클래스에서 시작해야
 * 모듈 설정 없이 IDE / jar 로 바로 실행할 수 있다.
 */
public class Launcher {
    public static void main(String[] args) {
        App.main(args);
    }
}
