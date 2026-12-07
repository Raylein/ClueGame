package clueGame.screen;

import clueGame.Board;
import clueGame.BoardCell;
import clueGame.HumanPlayer;
import clueGame.Player;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Random;

public class BoardGUI extends JPanel {

    private static final Random RANDOM = new Random();
    private GameControlPanel controlPanel;
    private final Board board;

    private int currentPlayerIndex = 0;
    private int currentRoll = 0;

    private boolean waitingForHumanMove = false;
    private boolean gameStarted = false;
    private boolean humanMoveComplete = false;

    public BoardGUI(Board board) {

        this.board = board;

        addMouseListener(new MouseAdapter() {

            @Override
            public void mouseClicked(MouseEvent e) {
                handleBoardClick(e.getX(), e.getY());
            }
        });
    }

    public void setControlPanel(GameControlPanel controlPanel) {
        this.controlPanel = controlPanel;
    }

    // Drawing the board
    @Override
    protected void paintComponent(Graphics g) {

        super.paintComponent(g);

        g.setFont(new Font("Arial", Font.BOLD, 12));

        if (board.getNumRows() == 0) {
            return;
        }

        int cellWidth = getWidth() / board.getNumColumns();
        int cellHeight = getHeight() / board.getNumRows();

        // Draw cells
        for (int row = 0; row < board.getNumRows(); row++) {

            for (int col = 0; col < board.getNumColumns(); col++) {

                board.getCell(row, col).draw(
                        g,
                        col * cellWidth,
                        row * cellHeight,
                        cellWidth,
                        cellHeight);
            }
        }

        // Draw room labels
        for (int row = 0; row < board.getNumRows(); row++) {

            for (int col = 0; col < board.getNumColumns(); col++) {

                BoardCell cell = board.getCell(row, col);

                if (cell.isLabel()) {

                    String roomName = cell.getRoom().getName();

                    g.setColor(Color.BLACK);

                    g.drawString(
                            roomName,
                            col * cellWidth + 2,
                            row * cellHeight + cellHeight / 2);
                }
            }
        }

        // Draw players
        for (Player player : board.getPlayers()) {
            player.draw(g, cellWidth, cellHeight);
        }
    }

    // Start game
    public void startGame() {

        if (gameStarted || board.getPlayers().isEmpty()) {
            return;
        }

        gameStarted = true;
        currentPlayerIndex = 0;
        board.updateOccupancy();

        startTurn();
    }

    // Start player turn
    private void startTurn() {

        if (board.getPlayers().isEmpty()) {
            return;
        }

        Player currentPlayer =
                board.getPlayers().get(currentPlayerIndex);

        currentRoll = RANDOM.nextInt(6) + 1;

        board.updateOccupancy();

        BoardCell start = currentPlayer.getCurrentCell();
        if (start.getIsRoom() && start.getRoom() != null
                && start.getRoom().getCenterCell() != null) {
            start = start.getRoom().getCenterCell();   // rooms connect only through their center
        }

        board.calcTargets(start, currentRoll);
        board.clearHighlights();

        if (controlPanel != null) {
            controlPanel.setTurn(currentPlayer);
            controlPanel.setRoll(currentRoll);
        }

        if (currentPlayer instanceof HumanPlayer) {

            waitingForHumanMove = true;
            humanMoveComplete = false;

            // Highlight legal moves
            for (BoardCell cell : board.getTargets()) {
                cell.setHighlighted(true);
            }

        } else {

            waitingForHumanMove = false;
            humanMoveComplete = true;

            // Computer chooses a legal move
            if (!board.getTargets().isEmpty()) {

                java.util.List<BoardCell> possibleMoves =
                        new ArrayList<>(board.getTargets());

                BoardCell destination =
                        possibleMoves.get(
                                RANDOM.nextInt(possibleMoves.size()));

                movePlayer(currentPlayer, destination);
            }
        }

        repaint();
    }

    // Move player
    private void movePlayer(Player player,
                            BoardCell destination) {

        player.setLocation(
                destination.getRow(),
                destination.getColumn());

        board.updateOccupancy();

        repaint();
    }

    // Advance turn
    public void nextPlayer() {

        if (!gameStarted) {
            return;
        }

        if (waitingForHumanMove && !humanMoveComplete) {

            JOptionPane.showMessageDialog(
                    this,
                    "Please select a valid destination before continuing.");

            return;
        }

        board.clearHighlights();

        waitingForHumanMove = false;

        currentPlayerIndex++;

        if (currentPlayerIndex >= board.getPlayers().size()) {
            currentPlayerIndex = 0;
        }

        startTurn();
    }

    // Handle mouse clicks
    private void handleBoardClick(int x, int y) {

        if (!waitingForHumanMove || humanMoveComplete) {
            return;
        }

        int cellWidth = getWidth() / board.getNumColumns();
        int cellHeight = getHeight() / board.getNumRows();

        if (cellWidth == 0 || cellHeight == 0) {
            return;
        }

        int column = x / cellWidth;
        int row = y / cellHeight;

        if (row < 0 || row >= board.getNumRows()
                || column < 0 || column >= board.getNumColumns()) {
            return;
        }

        BoardCell selectedCell = board.getCell(row, column);
        if (selectedCell.getIsRoom() && selectedCell.getRoom() != null
                && selectedCell.getRoom().getCenterCell() != null) {
            selectedCell = selectedCell.getRoom().getCenterCell();
        }

        // Check legal destination
        if (!board.getTargets().contains(selectedCell)) {

            JOptionPane.showMessageDialog(
                    this,
                    "That is not a valid destination. Please select a highlighted cell.");

            return;
        }

        Player currentPlayer =
                board.getPlayers().get(currentPlayerIndex);

        movePlayer(currentPlayer, selectedCell);

        board.clearHighlights();

        humanMoveComplete = true;
        waitingForHumanMove = false;

        repaint();
    }

    public int getCurrentRoll() {
        return currentRoll;
    }

    public Player getCurrentPlayer() {
        if (board.getPlayers().isEmpty()) {
            return null;
        }

        return board.getPlayers().get(currentPlayerIndex);
    }
}
