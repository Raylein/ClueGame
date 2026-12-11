package clueGame.screen;

import clueGame.Board;
import clueGame.BoardCell;
import clueGame.Card;
import clueGame.ComputerPlayer;
import clueGame.HumanPlayer;
import clueGame.Player;
import clueGame.Room;
import clueGame.Solution;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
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

    private ClueCardPanel cardPanel;
    private boolean gameOver = false;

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
        board.clearHighlights();

        BoardCell start = currentPlayer.getCurrentCell();

        if (start == null) {
            return;
        }

        if (start.getIsRoom() && start.getRoom() != null
                && start.getRoom().getCenterCell() != null) {
            start = start.getRoom().getCenterCell();
        }

        // Calculate movement destinations.
        board.calcTargets(start, currentRoll);

        if (controlPanel != null) {
            controlPanel.setTurn(currentPlayer);
            controlPanel.setRoll(currentRoll);
        }

        if (currentPlayer instanceof HumanPlayer) {

            // Skip the turn if the human is trapped in a room.
            if (start.getIsRoom() && board.getTargets().isEmpty()) {

                waitingForHumanMove = false;
                humanMoveComplete = true;

                JOptionPane.showMessageDialog(
                        this,
                        currentPlayer.getName()
                                + " is trapped in the room because another player "
                                + "is blocking the only exit. The turn is skipped."
                );

            } else {

                waitingForHumanMove = true;
                humanMoveComplete = false;

                for (BoardCell cell : board.getTargets()) {
                    cell.setHighlighted(true);
                }
            }

        } else {

            ComputerPlayer computer = (ComputerPlayer) currentPlayer;

            waitingForHumanMove = false;
            humanMoveComplete = true;

            Solution accusation = computer.createAccusation(
                    board.getPeopleCards(),
                    board.getRoomCards(),
                    board.getWeaponCards());

            if (accusation != null) {
                repaint();
                resolveAccusation(computer, accusation);
                return;
            }

            if (!board.getTargets().isEmpty()) {

                BoardCell[] targets =
                        board.getTargets().toArray(new BoardCell[0]);

                BoardCell destination =
                        computer.selectTarget(targets, board.getRoomCards());

                movePlayer(currentPlayer, destination);

                if (destination.getIsRoom()
                        && destination.getRoom() != null) {
                    makeComputerSuggestion(computer);
                }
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

    // Creates and handles a human player's suggestion.

    private void makeHumanSuggestion(Player human) {

        String[] people = new String[board.getPeopleCards().length];

        for (int i = 0; i < people.length; i++) {
            people[i] = board.getPeopleCards()[i].getCardName();
        }

        String[] weapons = new String[board.getWeaponCards().length];

        for (int i = 0; i < weapons.length; i++) {
            weapons[i] = board.getWeaponCards()[i].getCardName();
        }

        String personChoice;
        do {
            personChoice = (String) JOptionPane.showInputDialog(
                    this,
                    "Choose the person:",
                    "Make a Suggestion",
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    people,
                    people[0]);
        } while (personChoice == null);

        String weaponChoice;
        do {
            weaponChoice = (String) JOptionPane.showInputDialog(
                    this,
                    "Choose the weapon:",
                    "Make a Suggestion",
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    weapons,
                    weapons[0]);
        } while (weaponChoice == null);

        Card personCard = null;
        Card weaponCard = null;

        for (Card card : board.getPeopleCards()) {
            if (card.getCardName().equals(personChoice)) {
                personCard = card;
                break;
            }
        }

        for (Card card : board.getWeaponCards()) {
            if (card.getCardName().equals(weaponChoice)) {
                weaponCard = card;
                break;
            }
        }

        BoardCell currentCell = board.getCell(
                human.getRow(),
                human.getColumn());

        Card roomCard = null;

        if (currentCell.getRoom() != null) {
            String roomName = currentCell.getRoom().getName();

            for (Card card : board.getRoomCards()) {
                if (card.getCardName().equals(roomName)) {
                    roomCard = card;
                    break;
                }
            }
        }

        if (personCard != null && weaponCard != null && roomCard != null) {
            Solution suggestion = new Solution(
                    personCard,
                    roomCard,
                    weaponCard);

            moveSuggestedPerson(suggestion);
            showSuggestionResult(suggestion, human);
        }
    }


    // Creates and handles a computer player's suggestion.
    private void makeComputerSuggestion(ComputerPlayer computer) {

        Solution suggestion = computer.createSuggestion(
                board.getPeopleCards(),
                board.getRoomCards(),
                board.getWeaponCards());

        moveSuggestedPerson(suggestion);

        showSuggestionResult(suggestion, computer);
    }


    // Moves the suggested person into the suggested room.
    private void moveSuggestedPerson(Solution suggestion) {

        String suggestedPerson =
                suggestion.getPerson().getCardName();

        String suggestedRoom =
                suggestion.getRoom().getCardName();

        Player personToMove = null;

        for (Player player : board.getPlayers()) {
            if (player.getName().equals(suggestedPerson)) {
                personToMove = player;
                break;
            }
        }

        Room room = null;

        for (int row = 0; row < board.getNumRows() && room == null; row++) {
            for (int col = 0; col < board.getNumColumns(); col++) {

                BoardCell cell = board.getCell(row, col);

                if (cell.getRoom() != null
                        && cell.getRoom().getName().equals(suggestedRoom)) {

                    room = cell.getRoom();
                    break;
                }
            }
        }

        if (personToMove != null && room != null
                && room.getCenterCell() != null) {

            BoardCell center = room.getCenterCell();

            personToMove.setLocation(
                    center.getRow(),
                    center.getColumn());

            board.updateOccupancy();
        }
    }


    // Resolves the suggestion and displays its result.
    private void showSuggestionResult(Solution suggestion, Player suggester) {

        String guess =
                suggestion.getPerson().getCardName()
                        + ", " + suggestion.getRoom().getCardName()
                        + ", " + suggestion.getWeapon().getCardName();

        if (controlPanel != null) {
            controlPanel.setGuess(guess);
        }

        Card shownCard = board.handleSuggestion(suggestion, suggester);

        String result;

        if (shownCard == null) {

            result = "No new clue";

        } else if (suggester instanceof HumanPlayer) {
            result = shownCard.getCardName();

        } else {

            String disprovingPlayer = "another player";

            for (Player player : board.getPlayers()) {

                if (player != suggester
                        && player.getHand().contains(shownCard)) {

                    disprovingPlayer = player.getName();
                    break;
                }
            }

            result = "Suggestion disproved by " + disprovingPlayer;
        }

        if (cardPanel != null) {
            cardPanel.updatePanels(board.getPlayerCharacter());
        }

        if (controlPanel != null) {
            controlPanel.setGuessResult(result);
        }
    }

    // Advance turn
    public void nextPlayer() {

        if (!gameStarted || gameOver) {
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

        if (!waitingForHumanMove || humanMoveComplete || gameOver) {
            return;
        }

        int cellWidth = getWidth() / board.getNumColumns();
        int cellHeight = getHeight() / board.getNumRows();

        if (cellWidth <= 0 || cellHeight <= 0) {
            return;
        }

        // Use the same cell dimensions as paintComponent().
        int column = x / cellWidth;
        int row = y / cellHeight;

        if (row < 0 || row >= board.getNumRows()
                || column < 0 || column >= board.getNumColumns()) {
            return;
        }

        BoardCell selectedCell = board.getCell(row, column);

        // Convert any clicked room tile to its center cell.
        if (selectedCell.getIsRoom()
                && selectedCell.getRoom() != null
                && selectedCell.getRoom().getCenterCell() != null) {

            selectedCell = selectedCell.getRoom().getCenterCell();
        }

        // Check whether the selected cell is a legal target.
        boolean validDestination = false;

        for (BoardCell target : board.getTargets()) {
            if (target.getRow() == selectedCell.getRow()
                    && target.getColumn() == selectedCell.getColumn()) {
                validDestination = true;
                break;
            }
        }

        if (!validDestination) {
            JOptionPane.showMessageDialog(
                    this,
                    "That is not a valid destination. Please select a highlighted cell.");
            return;
        }

        Player currentPlayer =
                board.getPlayers().get(currentPlayerIndex);

        movePlayer(currentPlayer, selectedCell);

        if (selectedCell.getIsRoom() && selectedCell.getRoom() != null) {
            makeHumanSuggestion(currentPlayer);
        }

        board.clearHighlights();

        humanMoveComplete = true;
        waitingForHumanMove = false;

        repaint();
    }

    public void makeAccusation() {

        if (gameOver) {
            return;
        }

        Player current = getCurrentPlayer();

        if (!(current instanceof HumanPlayer)) {
            JOptionPane.showMessageDialog(this, "It's not your turn!",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (!waitingForHumanMove || humanMoveComplete) {
            JOptionPane.showMessageDialog(this,
                    "You can only make an accusation at the beginning of your turn.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        JComboBox<String> personBox = new JComboBox<>(names(board.getPeopleCards()));
        JComboBox<String> roomBox = new JComboBox<>(names(board.getRoomCards()));
        JComboBox<String> weaponBox = new JComboBox<>(names(board.getWeaponCards()));

        JPanel panel = new JPanel(new GridLayout(0, 2, 5, 5));
        panel.add(new JLabel("Person:"));
        panel.add(personBox);
        panel.add(new JLabel("Room:"));
        panel.add(roomBox);
        panel.add(new JLabel("Weapon:"));
        panel.add(weaponBox);

        int choice = JOptionPane.showConfirmDialog(this, panel,
                "Make an Accusation", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        Card person = findCard(board.getPeopleCards(), (String) personBox.getSelectedItem());
        Card room = findCard(board.getRoomCards(), (String) roomBox.getSelectedItem());
        Card weapon = findCard(board.getWeaponCards(), (String) weaponBox.getSelectedItem());

        resolveAccusation(current, new Solution(person, room, weapon));
    }

    // Shows the accusation and result, then ends the game
    private void resolveAccusation(Player accuser, Solution accusation) {

        boolean correct = board.checkAccusation(
                accusation.getPerson(),
                accusation.getWeapon(),
                accusation.getRoom());

        String text = accuser.getName() + " accuses:\n"
                + "Person: " + accusation.getPerson().getCardName() + "\n"
                + "Room: " + accusation.getRoom().getCardName() + "\n"
                + "Weapon: " + accusation.getWeapon().getCardName() + "\n\n";

        if (correct) {
            text += "The accusation is CORRECT. " + accuser.getName() + " wins!";
        } else {
            Solution s = board.getSolution();
            text += "The accusation is INCORRECT. " + accuser.getName() + " loses!\n"
                    + "Solution: " + s.getPerson().getCardName() + ", "
                    + s.getRoom().getCardName() + ", "
                    + s.getWeapon().getCardName();
        }

        JOptionPane.showMessageDialog(this, text,
                correct ? "Game Over - Win" : "Game Over - Loss",
                JOptionPane.INFORMATION_MESSAGE);

        endGame();
    }

    private void endGame() {
        gameOver = true;
        waitingForHumanMove = false;
        humanMoveComplete = true;
        board.clearHighlights();
        if (controlPanel != null) {
            controlPanel.setControlsEnabled(false);
        }
        repaint();
    }

    private String[] names(Card[] cards) {
        String[] result = new String[cards.length];
        for (int i = 0; i < cards.length; i++) {
            result[i] = cards[i].getCardName();
        }
        return result;
    }

    private Card findCard(Card[] cards, String name) {
        for (Card c : cards) {
            if (c.getCardName().equals(name)) {
                return c;
            }
        }
        return null;
    }

    public int getCurrentRoll() {
        return currentRoll;
    }
    public void setCardPanel(ClueCardPanel cardPanel) {
        this.cardPanel = cardPanel;
    }

    public Player getCurrentPlayer() {
        if (board.getPlayers().isEmpty()) {
            return null;
        }

        return board.getPlayers().get(currentPlayerIndex);
    }
}
