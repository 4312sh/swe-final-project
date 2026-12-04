package kr.jrpg.ui;

import javafx.application.Application;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.DoubleBinding;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import kr.jrpg.game.Game;

import java.util.Random;

/**
 * JavaFX 진입점. 1280×720 기준으로 그린 화면을 창 크기에 맞춰 비율 유지 확대/축소한다.
 * 화면 전환: app.show(new XxxScreen(app))
 */
public class App extends Application {
    private final StackPane holder = new StackPane();
    private Stage stage;
    private Screen current;
    private Game game;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        Assets.loadFonts();

        Group scaled = new Group(holder);
        StackPane root = new StackPane(scaled);
        root.setStyle("-fx-background-color: #0D0B26;");
        Scene scene = new Scene(root, Screen.W, Screen.H, Color.web("#0D0B26"));
        scene.getStylesheets().add(App.class.getResource("/css/theme.css").toExternalForm());

        DoubleBinding scale = Bindings.createDoubleBinding(
                () -> Math.min(scene.getWidth() / Screen.W, scene.getHeight() / Screen.H),
                scene.widthProperty(), scene.heightProperty());
        holder.scaleXProperty().bind(scale);
        holder.scaleYProperty().bind(scale);

        scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.F11) {
                stage.setFullScreen(!stage.isFullScreen());
                e.consume();
            } else if (current != null) {
                current.onKey(e);
            }
        });

        stage.setTitle("바톤 원정대 (가제)");
        stage.setScene(scene);
        stage.setMinWidth(640);
        stage.setMinHeight(400);
        show(new TitleScreen(this));
        stage.show();
    }

    public void show(Screen screen) {
        current = screen;
        holder.getChildren().setAll(screen);
        screen.onShown();
    }

    /** 새 런 시작 */
    public Game newGame() {
        game = new Game(new Random());
        return game;
    }

    public Game getGame() {
        return game;
    }

    public Stage getStage() {
        return stage;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
