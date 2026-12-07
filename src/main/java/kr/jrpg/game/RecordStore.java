package kr.jrpg.game;

import java.util.prefs.Preferences;

/** 최고 도달 스테이지 저장 (OS 사용자 설정 영역에 저장됨) */
public final class RecordStore {
    private static final String KEY = "bestStage";

    private RecordStore() {}

    private static Preferences prefs() {
        return Preferences.userNodeForPackage(RecordStore.class);
    }

    public static int getBestStage() {
        try {
            return prefs().getInt(KEY, 0);
        } catch (Exception e) {
            return 0;
        }
    }

    /** 기록 갱신 시 true */
    public static boolean submit(int stage) {
        if (stage <= getBestStage()) return false;
        try {
            prefs().putInt(KEY, stage);
        } catch (Exception ignored) {
            // 저장 실패해도 게임은 계속
        }
        return true;
    }
}
