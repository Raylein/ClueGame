package clueGame;

import java.awt.*;
import java.util.*;
import java.util.List;

public abstract class Player {
    private String name, color;
    private int row, column;
    protected Set<Card> hand = new HashSet<>();
    protected Set<Card> seen = new HashSet<>();
    protected BoardCell currentCell;
    private Map<Card, Player> seenBy = new HashMap<>();

    public Player(String name, String color, int row, int column) {
        this.name = name;
        this.color = color;
        this.row = row;
        this.column = column;
    }

    //Getters and Setters here
    public void setCurrentCell(BoardCell newCell) {
        currentCell = newCell;
    }

    public BoardCell getCurrentCell() {
        return currentCell;
    }

    public void updateHand(Card card) {
        hand.add(card);
    }

    public void updateSeen(Card card) {
        seen.add(card);
    }

    public Set<Card> getSeen() {
        return seen;
    }

    public void clearSeen() {
        seen.clear();
    }

    public String getName() {
        return name;
    }

    public String getColor() {
        return color;
    }

    public int getRow() {
        return row;
    }

    public int getColumn() {
        return column;
    }

    public Set<Card> getHand() {
        return hand;
    }

    public void setLocation(int row, int column) {
        this.row = row;
        this.column = column;

        Board board = Board.getInstance();
        currentCell = board.getCell(row, column);
    }

    //Disproves the suggestion made by the player.
    public Card disproveSuggestion(Solution suggestion) {
        List<Card> matches = new ArrayList<>();
        for (Card c : hand) {
            if (c.equals(suggestion.getPerson()) || c.equals(suggestion.getWeapon()) || c.equals(suggestion.getRoom())) {
                matches.add(c);
            }
        }

        if (matches.isEmpty()) {
            return null;
        }
        return matches.get(new Random().nextInt(matches.size()));
    }

    //Updates cards through out thr game as they get played/seen by other players.
    public void updateSeen(Card card, Player player) {
        seen.add(card);
        seenBy.put(card, player);
    }

    public Map<Card, Player> getSeenBy() {
        return seenBy;
    }

    //Draws the current location of all the players at the current time on the board.
    public void draw(Graphics g, int cellWidth, int cellHeight) {

        if (currentCell == null) {
            return;
        }

        Board board = Board.getInstance();

        // Find all players occupying the same cell.
        List<Player> playersInCell = new ArrayList<>();

        for (Player player : board.getPlayers()) {
            if (player.getCurrentCell() != null
                    && player.getCurrentCell().getRow() == currentCell.getRow()
                    && player.getCurrentCell().getColumn() == currentCell.getColumn()) {

                playersInCell.add(player);
            }
        }

        int index = playersInCell.indexOf(this);

        if (index < 0) {
            return;
        }

        // Arrange overlapping players in a small grid.
        int columns = 2;
        int rows = (playersInCell.size() + columns - 1) / columns;

        int diameter = Math.min(
                (cellWidth - 4) / columns,
                (cellHeight - 4) / rows
        );

        diameter = Math.max(diameter, 2);

        int x = currentCell.getColumn() * cellWidth;
        int y = currentCell.getRow() * cellHeight;

        int playerX = x + (index % columns) * diameter + 2;
        int playerY = y + (index / columns) * diameter + 2;

        g.setColor(getPlayerColor());
        g.fillOval(playerX, playerY, diameter, diameter);
    }

    private Color getPlayerColor() {
        switch (color.toLowerCase()) {
            case "red":
                return Color.RED;
            case "green":
                return Color.GREEN;
            case "purple":
                return new Color(128, 0, 128);
            case "yellow":
                return Color.YELLOW;
            case "white":
                return Color.LIGHT_GRAY;
            case "pink":
                return Color.PINK;
            default:
                return Color.WHITE;
        }
    }

}
