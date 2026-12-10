package clueGame.screen;

import clueGame.BadConfigFormatException;
import clueGame.Board;
import clueGame.HumanPlayer;

import javax.swing.*;
import java.awt.*;
import java.io.FileNotFoundException;

public class ClueGame extends JFrame {

    private final Board board;
    private final BoardGUI boardGUI;

    private final GameControlPanel controlPanel;
    private final ClueCardPanel cardPanel;

    public ClueGame(Board board) {

        this.board = board;

        // Create the front end
        boardGUI = new BoardGUI(board);

        setTitle("Clue Game");
        setSize(1000, 800);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // Create panels
        controlPanel = new GameControlPanel();
        boardGUI.setControlPanel(controlPanel);
        controlPanel.setNextListener(e -> boardGUI.nextPlayer());
        controlPanel.setAccusationListener(e -> boardGUI.makeAccusation());
        cardPanel = new ClueCardPanel();
        boardGUI.setCardPanel(cardPanel);

        // Add panels to frame
        add(boardGUI, BorderLayout.CENTER);
        add(controlPanel, BorderLayout.SOUTH);
        add(cardPanel, BorderLayout.EAST);

        // Set up human player's information
        HumanPlayer human = board.getPlayerCharacter();

        controlPanel.setTurn(human);
        cardPanel.updatePanels(human);


        setLocationRelativeTo(null);

    }

    static void main(String[] args) {

        Board board = Board.getInstance();

        board.setConfigFiles(
                "ClueLayout.csv",
                "ClueSetup.txt");

        try {

            board.initialize();

        } catch (FileNotFoundException | BadConfigFormatException e) {

            JOptionPane.showMessageDialog(
                    null,
                    "Could not load config: " + e,
                    "Error",
                    JOptionPane.ERROR_MESSAGE);

            return;
        }

        SwingUtilities.invokeLater(() -> {

            JOptionPane.showMessageDialog(
                    null,
                    "Welcome to Clue!\n\nSolve the mystery and find the culprit!",
                    "Welcome to Clue",
                    JOptionPane.INFORMATION_MESSAGE);

            ClueGame game = new ClueGame(board);

            game.setVisible(true);

            // Start game using BoardGUI
            game.boardGUI.startGame();
        });
    }
}
