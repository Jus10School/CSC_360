package com.justinhollis;

import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.input.MouseEvent;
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

    private FileProfileRepository profileRepository;
    private PlayerProfile activeProfile;
    private GameManager gameManager;
    private StatisticsService statistics;
    private Stage stage;
    private BrainGame currentGame;
    private boolean reactionReady;
    private PauseTransition transition;
    private Label messageLabel;
    private Label promptLabel;
    private TextField answerField;
    private TextField newProfileNameField;
    private Label profileErrorLabel;
    private Button actionButton;

    /**
     * Initializes the single application window and its game-selection screen.
     *
     * @param primaryStage the JavaFX application window
     */
    @Override
    public void start(Stage primaryStage) {
        stage = primaryStage;
        profileRepository = new FileProfileRepository(
                java.nio.file.Paths.get("brain-games-profiles.tsv"),
                java.nio.file.Paths.get("brain-games-results.tsv"));

        Scene scene = new Scene(createProfileSelectionView(), 760, 560);
        stage.setTitle("Brain Training");
        stage.setMinWidth(560);
        stage.setMinHeight(460);
        stage.setScene(scene);
        stage.setMaximized(true);
        stage.show();
    }

    /**
     * Stops the application and cancels any active reaction-time transition.
     *
     * @throws Exception if the application cannot complete shutdown
     */
    @Override
    public void stop() throws Exception {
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

    private Parent createProfileSelectionView() {
        VBox content = new VBox(18);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(36));
        content.setStyle("-fx-background-color: " + BACKGROUND_COLOR + ";");

        Label title = new Label("Choose a player");
        title.setStyle("-fx-font-size: 30px; -fx-font-weight: bold; -fx-text-fill: #1d2b45;");
        Label subtitle = new Label("Each player has a separate game history and statistics.");
        subtitle.setStyle("-fx-text-fill: #58657a;");

        VBox profileButtons = new VBox(10);
        profileButtons.setMaxWidth(360);
        profileButtons.setAlignment(Pos.CENTER);
        profileButtons.setFillWidth(false);
        for (PlayerProfile profile : profileRepository.getProfiles()) {
            Button button = new Button(profileOptionLabel(profile));
            button.setPrefWidth(300);
            button.setPrefHeight(42);
            button.setOnAction(event -> selectProfile(profile));
            profileButtons.getChildren().add(button);
        }
        ScrollPane profileList = new ScrollPane(profileButtons);
        profileList.setFitToWidth(true);
        profileList.setPrefViewportWidth(360);
        profileList.setMaxWidth(360);
        profileList.setMaxHeight(250);
        profileList.setStyle("-fx-background: transparent; -fx-background-color: transparent;");

        Button createButton = new Button("Create profile");
        createButton.setOnAction(event -> stage.getScene().setRoot(createProfileView()));
        Button manageButton = new Button("Manage profiles");
        manageButton.setOnAction(event -> stage.getScene().setRoot(createProfileManagementView()));
        content.getChildren().addAll(title, subtitle, profileList, createButton, manageButton);
        return content;
    }

    private Parent createProfileView() {
        VBox content = new VBox(18);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(48));
        content.setStyle("-fx-background-color: " + BACKGROUND_COLOR + ";");

        Label title = new Label("Create player");
        title.setStyle("-fx-font-size: 30px; -fx-font-weight: bold; -fx-text-fill: #1d2b45;");
        Label subtitle = new Label("Choose a name for this player's game history.");
        subtitle.setStyle("-fx-font-size: 16px; -fx-text-fill: #58657a;");

        newProfileNameField = new TextField();
        newProfileNameField.setPromptText("Player name");
        newProfileNameField.setMaxWidth(360);
        newProfileNameField.setPrefHeight(44);
        newProfileNameField.setOnAction(event -> createProfile());

        profileErrorLabel = new Label();
        profileErrorLabel.setStyle("-fx-text-fill: #a83232;");
        profileErrorLabel.setWrapText(true);

        Button createButton = new Button("Create profile");
        createButton.setPrefWidth(200);
        createButton.setPrefHeight(42);
        createButton.setOnAction(event -> createProfile());
        Button cancelButton = new Button("Cancel");
        cancelButton.setPrefWidth(200);
        cancelButton.setPrefHeight(42);
        cancelButton.setOnAction(event ->
                stage.getScene().setRoot(createProfileSelectionView()));

        content.getChildren().addAll(
                title, subtitle, newProfileNameField, profileErrorLabel, createButton, cancelButton);
        newProfileNameField.requestFocus();
        return content;
    }

    private Parent createProfileManagementView() {
        VBox content = new VBox(16);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(32));
        content.setStyle("-fx-background-color: " + BACKGROUND_COLOR + ";");

        Label title = new Label("Manage profiles");
        title.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: #1d2b45;");
        VBox profileRows = new VBox(12);
        profileRows.setMaxWidth(500);
        List<PlayerProfile> profiles = profileRepository.getProfiles();
        for (PlayerProfile profile : profiles) {
            Label name = new Label(profileOptionLabel(profile));
            name.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(name, javafx.scene.layout.Priority.ALWAYS);

            Button renameButton = new Button("Rename");
            renameButton.setOnAction(event -> promptRenameProfile(profile));
            Button deleteButton = new Button("Delete");
            deleteButton.setDisable(profiles.size() == 1);
            deleteButton.setOnAction(event -> confirmDeleteProfile(profile));
            HBox row = new HBox(10, name, renameButton, deleteButton);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(12));
            row.setStyle("-fx-background-color: white; -fx-background-radius: 8px;");
            profileRows.getChildren().add(row);
        }

        Button backButton = new Button("Back to player selection");
        backButton.setOnAction(event -> showProfileSelection());
        content.getChildren().addAll(title, profileRows, backButton);
        return content;
    }

    private String profileOptionLabel(PlayerProfile profile) {
        return profile.getName();
    }

    private void selectProfile(PlayerProfile profile) {
        try {
            ResultRepository resultRepository = new FileResultRepository(
                    profileRepository.getResultsPath(profile).toString());
            gameManager = new GameManager(resultRepository);
            statistics = new StatisticsService(resultRepository);
            activeProfile = profile;
            stage.getScene().setRoot(createHomeView());
        } catch (IllegalStateException | UncheckedIOException exception) {
            showError("Could not load player data", exception.getMessage());
        }
    }

    private void createProfile() {
        try {
            PlayerProfile profile = profileRepository.createProfile(newProfileNameField.getText());
            selectProfile(profile);
        } catch (IllegalArgumentException | UncheckedIOException exception) {
            profileErrorLabel.setText(exception.getMessage());
            newProfileNameField.requestFocus();
        }
    }

    private void promptRenameProfile(PlayerProfile profile) {
        TextInputDialog dialog = new TextInputDialog(profile.getName());
        dialog.setTitle("Rename profile");
        dialog.setHeaderText("Choose a new name for this player.");
        dialog.setContentText("Player name:");
        Optional<String> enteredName = dialog.showAndWait();
        if (enteredName.isEmpty()) {
            return;
        }
        try {
            profileRepository.renameProfile(profile.getId(), enteredName.get());
            stage.getScene().setRoot(createProfileManagementView());
        } catch (IllegalArgumentException | UncheckedIOException exception) {
            showError("Could not rename profile", exception.getMessage());
        }
    }

    private void confirmDeleteProfile(PlayerProfile profile) {
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Delete profile");
        confirmation.setHeaderText("Delete " + profile.getName() + "?");
        confirmation.setContentText("This also permanently deletes this player's game history.");
        if (confirmation.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }
        try {
            profileRepository.deleteProfile(profile.getId());
            stage.getScene().setRoot(createProfileManagementView());
        } catch (IllegalArgumentException | IllegalStateException | UncheckedIOException exception) {
            showError("Could not delete profile", exception.getMessage());
        }
    }

    private void showProfileSelection() {
        activeProfile = null;
        gameManager = null;
        statistics = null;
        currentGame = null;
        stage.getScene().setRoot(createProfileSelectionView());
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private Parent createHomeView() {
        VBox content = new VBox(16);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(36));
        content.setStyle("-fx-background-color: " + BACKGROUND_COLOR + ";");

        Label title = new Label("Brain Training");
        title.setStyle("-fx-font-size: 32px; -fx-font-weight: bold; -fx-text-fill: #1d2b45;");
        Label subtitle = new Label("Welcome, " + activeProfile.getName() + ". Choose a game.");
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
        Button switchPlayerButton = new Button("Switch player");
        switchPlayerButton.setOnAction(event -> showProfileSelection());
        content.getChildren().addAll(
                title, subtitle, gameButtons, statisticsButton, switchPlayerButton, history);
        return content;
    }

    private Parent createStatisticsView() {
        VBox content = new VBox(22);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(36));
        content.setStyle("-fx-background-color: " + BACKGROUND_COLOR + ";");

        Label title = new Label(activeProfile.getName() + " - Game Statistics");
        title.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: #1d2b45;");
        GridPane table = new GridPane();
        table.setHgap(28);
        table.setVgap(16);
        table.setPadding(new Insets(22));
        table.setStyle("-fx-background-color: white; -fx-background-radius: 10px;");
        table.add(tableLabel("Game", true), 0, 0);
        table.add(tableLabel("Times played", true), 1, 0);
        table.add(tableLabel("Average score", true), 2, 0);
        table.add(tableLabel("High score", true), 3, 0);

        for (int i = 0; i < GAME_NAMES.size(); i++) {
            String gameName = GAME_NAMES.get(i);
            int gamesPlayed = statistics.getGamesPlayed(gameName);
            GameResult best = statistics.getPersonalBest(gameName);
            String averageScore = gamesPlayed == 0
                    ? "N/A"
                    : String.format(Locale.ROOT, "%.1f %s",
                            statistics.calculateAverageScore(gameName), best.getScoreUnit());
            String highScore = formatScore(best);
            int row = i + 1;
            table.add(tableLabel(gameName, false), 0, row);
            table.add(tableLabel(Integer.toString(gamesPlayed), false), 1, row);
            table.add(tableLabel(averageScore, false), 2, row);
            table.add(tableLabel(highScore, false), 3, row);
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
        root.addEventHandler(MouseEvent.MOUSE_CLICKED, event -> {
            if (currentGame instanceof ReactionTimeGame && !isWithin(event.getTarget(), cancelButton)) {
                handleReactionClick();
            }
        });
        stage.getScene().setRoot(root);
    }

    private void prepareReactionRound() {
        reactionReady = false;
        messageLabel.setText("Wait for the signal. Click anywhere when it appears.");
        promptLabel.setText("");
        actionButton.setVisible(false);
        actionButton.setManaged(false);

        int delay = ThreadLocalRandom.current().nextInt(1500, 3501);
        pause(delay, () -> {
            ReactionTimeGame game = (ReactionTimeGame) currentGame;
            game.beginResponseWindow();
            reactionReady = true;
            messageLabel.setText("Click as quickly as you can!");
            promptLabel.setText("GO!");
        });
    }

    private void handleReactionClick() {
        if (!reactionReady) {
            stopTransition();
            gameManager.cancelGame();
            currentGame = null;
            showReactionFailureView();
            return;
        }

        ((ReactionTimeGame) currentGame).recordResponse();
        reactionReady = false;
        finishGame();
    }

    private void showReactionFailureView() {
        VBox content = new VBox(18);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(36));
        content.setStyle("-fx-background-color: " + BACKGROUND_COLOR + ";");

        Label title = new Label("False start!");
        title.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: #a83232;");
        Label message = new Label("You clicked before the signal. Wait for GO next time.");
        message.setStyle("-fx-font-size: 16px; -fx-text-fill: #58657a;");
        Button retryButton = new Button("Retry");
        retryButton.setPrefWidth(180);
        retryButton.setOnAction(event -> startGame(new ReactionTimeGame()));
        Button homeButton = new Button("Back to games");
        homeButton.setPrefWidth(180);
        homeButton.setOnAction(event -> showHome());
        content.getChildren().addAll(title, message, retryButton, homeButton);
        stage.getScene().setRoot(content);
    }

    private boolean isWithin(Object target, Node ancestor) {
        if (!(target instanceof Node)) {
            return false;
        }
        Node node = (Node) target;
        while (node != null) {
            if (node == ancestor) {
                return true;
            }
            node = node.getParent();
        }
        return false;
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
            List<Integer> sequence = parseSequenceAnswer(answer);
            if (sequence == null) {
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

    private List<Integer> parseSequenceAnswer(String answer) {
        String normalized = answer.trim();
        if (normalized.isEmpty()) {
            return null;
        }

        String[] values = normalized.split("\\s+");
        if (values.length == 1 && values[0].matches("\\d{2,}")) {
            List<Integer> digits = new ArrayList<>();
            for (char digit : values[0].toCharArray()) {
                digits.add(Character.digit(digit, 10));
            }
            return digits;
        }

        List<Integer> sequence = new ArrayList<>();
        try {
            for (String value : values) {
                sequence.add(Integer.parseInt(value));
            }
            return sequence;
        } catch (NumberFormatException exception) {
            return null;
        }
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
