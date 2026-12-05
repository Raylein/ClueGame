
package clueGame.screen;

import clueGame.*;

import java.awt.BorderLayout;
import java.io.FileNotFoundException;
import javax.swing.*;

public class ClueGame extends JFrame {

    private Board board;
    private BoardGUI boardGUI;

    private GameControlPanel controlPanel;
    private ClueCardPanel cardPanel;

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
        cardPanel = new ClueCardPanel();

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

    public static void main(String[] args) {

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
