package com.justinhollis;

import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

/**
 * JavaFX entry point for the brain-training application.
 */
public class App extends Application {
    private static final String BACKGROUND_COLOR = "#f3f5f9";
    private static final String PRIMARY_COLOR = "#3157a4";
    private static final List<String> GAME_NAMES = List.of(
            "Reaction Time", "Number Memory", "Sequence Memory", "Letter Memory");

    private final ResultRepository repository =
            new FileResultRepository("brain-games-results.tsv");
    private GameManager gameManager;
    private StatisticsService statistics;
    private Stage stage;
    private BrainGame currentGame;
    private PauseTransition transition;
    private Label messageLabel;
    private Label promptLabel;
    private TextField answerField;
    private Button actionButton;

    /**
     * Initializes the single application window and its game-selection screen.
     *
     * @param primaryStage the JavaFX application window
     */
    @Override
    public void start(Stage primaryStage) {
        stage = primaryStage;
        gameManager = new GameManager(repository);
        statistics = new StatisticsService(repository);

        Scene scene = new Scene(createHomeView(), 760, 560);
        stage.setTitle("Brain Training");
        stage.setMinWidth(560);
        stage.setMinHeight(460);
        stage.setScene(scene);
        stage.show();
    }

    @Override
    public void stop() {
        stopTransition();
    }

    /**
     * Launches the JavaFX application.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {
        launch(args);
    }

    private Parent createHomeView() {
        VBox content = new VBox(16);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(36));
        content.setStyle("-fx-background-color: " + BACKGROUND_COLOR + ";");

        Label title = new Label("Brain Training");
        title.setStyle("-fx-font-size: 32px; -fx-font-weight: bold; -fx-text-fill: #1d2b45;");
        Label subtitle = new Label("Choose a game to begin");
        subtitle.setStyle("-fx-font-size: 16px; -fx-text-fill: #58657a;");

        VBox gameButtons = new VBox(12,
                gameButton("Reaction Time", ReactionTimeGame::new),
                gameButton("Number Memory", NumberMemoryGame::new),
                gameButton("Sequence Memory", SequenceMemoryGame::new),
                gameButton("Letter Memory", LetterMemoryGame::new));
        gameButtons.setMaxWidth(320);

        Label history = new Label("Games played: " + gameManager.getGameHistory().size());
        history.setStyle("-fx-text-fill: #58657a;");
        Button statisticsButton = new Button("Statistics");
        statisticsButton.setPrefWidth(200);
        statisticsButton.setPrefHeight(40);
        statisticsButton.setStyle("-fx-font-size: 15px; -fx-background-color: " + PRIMARY_COLOR
                + "; -fx-text-fill: white; -fx-background-radius: 6px;");
        statisticsButton.setOnAction(event -> stage.getScene().setRoot(createStatisticsView()));
        content.getChildren().addAll(title, subtitle, gameButtons, statisticsButton, history);
        return content;
    }

    private Parent createStatisticsView() {
        VBox content = new VBox(22);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(36));
        content.setStyle("-fx-background-color: " + BACKGROUND_COLOR + ";");

        Label title = new Label("Game Statistics");
        title.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: #1d2b45;");
        GridPane table = new GridPane();
        table.setHgap(28);
        table.setVgap(16);
        table.setPadding(new Insets(22));
        table.setStyle("-fx-background-color: white; -fx-background-radius: 10px;");
        table.add(tableLabel("Game", true), 0, 0);
        table.add(tableLabel("Times played", true), 1, 0);
        table.add(tableLabel("Average score", true), 2, 0);

        for (int i = 0; i < GAME_NAMES.size(); i++) {
            String gameName = GAME_NAMES.get(i);
            int gamesPlayed = statistics.getGamesPlayed(gameName);
            GameResult best = statistics.getPersonalBest(gameName);
            String averageScore = gamesPlayed == 0
                    ? "N/A"
                    : String.format(Locale.ROOT, "%.1f %s",
                            statistics.calculateAverageScore(gameName), best.getScoreUnit());
            int row = i + 1;
            table.add(tableLabel(gameName, false), 0, row);
            table.add(tableLabel(Integer.toString(gamesPlayed), false), 1, row);
            table.add(tableLabel(averageScore, false), 2, row);
        }

        Button backButton = new Button("Back to games");
        backButton.setPrefWidth(180);
        backButton.setOnAction(event -> showHome());
        content.getChildren().addAll(title, table, backButton);
        return content;
    }

    private Label tableLabel(String text, boolean header) {
        Label label = new Label(text);
        label.setStyle(header
                ? "-fx-font-weight: bold; -fx-text-fill: #1d2b45;"
                : "-fx-text-fill: #58657a;");
        return label;
    }

    private Button gameButton(String text, Supplier<BrainGame> gameFactory) {
        Button button = new Button(text);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setPrefHeight(44);
        button.setStyle("-fx-font-size: 15px; -fx-background-color: white;"
                + "-fx-text-fill: " + PRIMARY_COLOR + "; -fx-border-color: #d7deea;"
                + "-fx-border-radius: 6px; -fx-background-radius: 6px;");
        button.setOnAction(event -> startGame(gameFactory.get()));
        return button;
    }

    private void startGame(BrainGame game) {
        currentGame = game;
        gameManager.startGame(game);
        showGameView();
        if (game instanceof ReactionTimeGame) {
            prepareReactionRound();
        } else {
            presentMemoryRound();
        }
    }

    private void showGameView() {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: " + BACKGROUND_COLOR + ";");

        Button cancelButton = new Button("Cancel game");
        cancelButton.setOnAction(event -> cancelGame());
        HBox topBar = new HBox(cancelButton);
        topBar.setAlignment(Pos.CENTER_RIGHT);
        root.setTop(topBar);

        VBox card = new VBox(20);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(36));
        card.setMaxWidth(520);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 12px;"
                + "-fx-border-color: #e0e5ee; -fx-border-radius: 12px;");

        Label title = new Label(currentGame.getGameName());
        title.setStyle("-fx-font-size: 26px; -fx-font-weight: bold; -fx-text-fill: #1d2b45;");
        messageLabel = new Label();
        messageLabel.setWrapText(true);
        messageLabel.setStyle("-fx-font-size: 16px; -fx-text-fill: #58657a;");
        promptLabel = new Label();
        promptLabel.setStyle("-fx-font-size: 34px; -fx-font-weight: bold; -fx-text-fill: "
                + PRIMARY_COLOR + ";");
        answerField = new TextField();
        answerField.setMaxWidth(300);
        answerField.setPromptText("Your answer");
        answerField.setVisible(false);
        answerField.setManaged(false);
        answerField.setOnAction(event -> submitAnswer());

        actionButton = new Button("Submit");
        actionButton.setPrefWidth(180);
        actionButton.setPrefHeight(42);
        actionButton.setStyle("-fx-font-size: 15px; -fx-background-color: " + PRIMARY_COLOR
                + "; -fx-text-fill: white; -fx-background-radius: 6px;");
        actionButton.setVisible(false);
        actionButton.setManaged(false);
        actionButton.setOnAction(event -> submitAnswer());

        card.getChildren().addAll(title, messageLabel, promptLabel, answerField, actionButton);
        root.setCenter(card);
        BorderPane.setAlignment(card, Pos.CENTER);
        stage.getScene().setRoot(root);
    }

    private void prepareReactionRound() {
        messageLabel.setText("Get ready. Click when the signal appears.");
        promptLabel.setText("");
        actionButton.setVisible(false);
        actionButton.setManaged(false);

        int delay = ThreadLocalRandom.current().nextInt(1500, 3501);
        pause(delay, () -> {
            ReactionTimeGame game = (ReactionTimeGame) currentGame;
            game.beginResponseWindow();
            messageLabel.setText("Click as quickly as you can!");
            promptLabel.setText("GO!");
            actionButton.setText("React!");
            actionButton.setVisible(true);
            actionButton.setManaged(true);
            actionButton.setOnAction(event -> {
                game.recordResponse();
                finishGame();
            });
        });
    }

    private void presentMemoryRound() {
        answerField.clear();
        answerField.setVisible(false);
        answerField.setManaged(false);
        actionButton.setVisible(false);
        actionButton.setManaged(false);

        if (currentGame instanceof NumberMemoryGame) {
            messageLabel.setText("Memorize the number.");
            promptLabel.setText(((NumberMemoryGame) currentGame).getCurrentNumber());
            pause(2500, this::showAnswerControls);
        } else if (currentGame instanceof LetterMemoryGame) {
            messageLabel.setText("Memorize the letters.");
            promptLabel.setText(((LetterMemoryGame) currentGame).getCurrentLetters());
            pause(2500, this::showAnswerControls);
        } else if (currentGame instanceof SequenceMemoryGame) {
            messageLabel.setText("Memorize the sequence in order.");
            showSequenceStep(((SequenceMemoryGame) currentGame).getCurrentSequence(), 0);
        }
    }

    private void showSequenceStep(List<Integer> sequence, int index) {
        if (index == sequence.size()) {
            promptLabel.setText("");
            messageLabel.setText("Enter the sequence, separated by spaces.");
            showAnswerControls();
            return;
        }
        promptLabel.setText(Integer.toString(sequence.get(index)));
        pause(700, () -> {
            promptLabel.setText("");
            pause(300, () -> showSequenceStep(sequence, index + 1));
        });
    }

    private void showAnswerControls() {
        promptLabel.setText("");
        answerField.setVisible(true);
        answerField.setManaged(true);
        actionButton.setText("Submit");
        actionButton.setOnAction(event -> submitAnswer());
        actionButton.setVisible(true);
        actionButton.setManaged(true);
        answerField.requestFocus();
    }

    private void submitAnswer() {
        String answer = answerField.getText();
        boolean correct;
        if (currentGame instanceof NumberMemoryGame) {
            correct = ((NumberMemoryGame) currentGame).checkAnswer(answer);
        } else if (currentGame instanceof LetterMemoryGame) {
            correct = ((LetterMemoryGame) currentGame).checkAnswer(answer);
        } else {
            List<Integer> sequence = new ArrayList<>();
            try {
                for (String value : answer.trim().split("\\s+")) {
                    sequence.add(Integer.parseInt(value));
                }
            } catch (NumberFormatException exception) {
                messageLabel.setText("Enter whole numbers separated by spaces.");
                answerField.requestFocus();
                return;
            }
            correct = ((SequenceMemoryGame) currentGame).checkSequence(sequence);
        }

        if (!correct) {
            finishGame();
            return;
        }

        messageLabel.setText("Correct! The next round is harder.");
        currentGame.startGame();
        pause(650, this::presentMemoryRound);
    }

    private void finishGame() {
        stopTransition();
        try {
            gameManager.endGame();
        } catch (UncheckedIOException exception) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Could not save result");
            alert.setHeaderText("Your game result could not be saved.");
            alert.setContentText(exception.getMessage());
            alert.showAndWait();
            messageLabel.setText("The result was not saved. You can retry.");
            promptLabel.setText("");
            answerField.setVisible(false);
            answerField.setManaged(false);
            actionButton.setText("Retry saving");
            actionButton.setOnAction(event -> finishGame());
            actionButton.setVisible(true);
            actionButton.setManaged(true);
            return;
        }

        GameResult result = currentGame.getResult();
        showResultView(result);
    }

    private void showResultView(GameResult result) {
        double average = statistics.calculateAverageScore(result.getGameName());
        GameResult personalBest = statistics.getPersonalBest(result.getGameName());
        VBox content = new VBox(18);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(36));
        content.setStyle("-fx-background-color: " + BACKGROUND_COLOR + ";");

        Label title = new Label("Game complete");
        title.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: #1d2b45;");
        Label score = new Label(result.getGameName() + ": " + formatScore(result));
        score.setStyle("-fx-font-size: 20px; -fx-text-fill: " + PRIMARY_COLOR + ";");
        Label stats = new Label("Average: " + String.format(Locale.ROOT, "%.0f %s",
                average, result.getScoreUnit())
                + "\nPersonal best: " + formatScore(personalBest)
                + "\nGames played: " + statistics.getTotalGamesPlayed());
        stats.setStyle("-fx-font-size: 15px; -fx-text-fill: #58657a;");
        stats.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);

        Button homeButton = new Button("Back to games");
        homeButton.setPrefWidth(180);
        homeButton.setOnAction(event -> showHome());
        content.getChildren().addAll(title, score, stats, homeButton);
        stage.getScene().setRoot(content);
    }

    private String formatScore(GameResult result) {
        if (result == null) {
            return "N/A";
        }
        return String.format(Locale.ROOT, "%.0f %s", result.getScore(), result.getScoreUnit());
    }

    private void cancelGame() {
        stopTransition();
        gameManager.cancelGame();
        currentGame = null;
        showHome();
    }

    private void showHome() {
        currentGame = null;
        stage.getScene().setRoot(createHomeView());
    }

    private void pause(int milliseconds, Runnable action) {
        stopTransition();
        transition = new PauseTransition(Duration.millis(milliseconds));
        transition.setOnFinished(event -> action.run());
        transition.play();
    }

    private void stopTransition() {
        if (transition != null) {
            transition.stop();
            transition = null;
        }
    }
}
