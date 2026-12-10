package clueGame;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.*;

public class Board {

    // Singleton
    private static Board theInstance;
    private final Set<BoardCell> targets = new HashSet<>();
    private final Set<Character> roomInitials = new HashSet<>();
    private final List<Player> players = new ArrayList<>();
    private int numRows, numColumns;
    private BoardCell[][] grid;
    private String layoutConfigFile, setupConfigFile;
    private final Map<Character, Room> roomMap = new HashMap<>();
    private Card[] availableDeck, peopleCards, weaponCards, roomCards;
    private final Set<ComputerPlayer> nonPlayerCharacters =
            new LinkedHashSet<>();
    private HumanPlayer playerCharacter;
    private Solution solution;

    private Board() {
    }

    public static Board getInstance() {
        if (theInstance == null) {
            theInstance = new Board();
        }
        return theInstance;
    }

    // Initialize board
    public void initialize()
            throws FileNotFoundException, BadConfigFormatException {

        loadSetupConfig();
        loadLayoutConfig();
        calcAdjacencies();
        deal();
    }

    public void setConfigFiles(String layoutConfigFile,
                               String setupConfigFile) {

        this.layoutConfigFile = layoutConfigFile;
        this.setupConfigFile = setupConfigFile;
    }

    // Configuration loading
    public void loadSetupConfig()
            throws FileNotFoundException, BadConfigFormatException {

        availableDeck = new Card[21];
        roomCards = new Card[10];
        peopleCards = new Card[6];
        weaponCards = new Card[5];

        roomMap.clear();
        roomInitials.clear();
        nonPlayerCharacters.clear();

        try (Scanner sc = new Scanner(new File(setupConfigFile))) {

            int peopleInt = 0;
            int weaponsInt = 0;
            int roomInt = 0;

            while (sc.hasNextLine()) {

                String line = sc.nextLine();

                if (line.isEmpty() || line.contains("//")) {
                    continue;
                }

                String[] parts = line.split(", ");

                if (!parts[0].equalsIgnoreCase("Room")
                        && !parts[0].equalsIgnoreCase("Space")
                        && !parts[0].equalsIgnoreCase("Character")
                        && !parts[0].equalsIgnoreCase("Weapon")) {

                    throw new BadConfigFormatException();
                }

                if (parts[0].equalsIgnoreCase("Room")
                        || parts[0].equalsIgnoreCase("Space")) {

                    if (parts[0].equalsIgnoreCase("Room")) {

                        roomCards[roomInt++] =
                                new Card(parts[1], CardType.ROOM);

                    }

                    Room room = new Room(parts[1]);

                    roomMap.put(parts[2].charAt(0), room);

                    if (parts[0].equalsIgnoreCase("Room")) {
                        roomInitials.add(parts[2].charAt(0));
                    }
                } else if (parts[0].equalsIgnoreCase("Character")) {

                    if (peopleInt == 0) {

                        playerCharacter =
                                new HumanPlayer(parts[1], parts[2], 0, 0);

                    } else {

                        ComputerPlayer computer =
                                new ComputerPlayer(
                                        parts[1], parts[2], peopleInt, 0);

                        nonPlayerCharacters.add(computer);
                    }

                    peopleCards[peopleInt] =
                            new Card(parts[1], CardType.PERSON);

                    peopleInt++;
                } else if (parts[0].equalsIgnoreCase("Weapon")) {

                    weaponCards[weaponsInt++] =
                            new Card(parts[1], CardType.WEAPON);
                }
            }

            DeckSetup();

            solution = new Solution(
                    peopleCards, roomCards, weaponCards);

        } catch (BadConfigFormatException e) {
            throw new BadConfigFormatException();
        }
    }

    public void setGrid()
            throws FileNotFoundException, BadConfigFormatException {

        numRows = 0;
        int tempColumn = -1;

        try (Scanner sc = new Scanner(new File(layoutConfigFile))) {

            while (sc.hasNextLine()) {

                String[] parts = sc.nextLine().split(",");

                numRows++;

                if (tempColumn == -1) {
                    tempColumn = parts.length;
                } else if (parts.length != tempColumn) {
                    throw new BadConfigFormatException();
                }

                numColumns = tempColumn;
            }

            grid = new BoardCell[numRows][numColumns];

        } catch (BadConfigFormatException e) {
            throw new BadConfigFormatException();
        }
    }

    //Loads up the initial config of the board and resets it when running a new game to ensure it is random each time.
    public void loadLayoutConfig()
            throws FileNotFoundException, BadConfigFormatException {

        setGrid();

        int tempRow = 0;

        try (Scanner sc = new Scanner(new File(layoutConfigFile))) {

            while (sc.hasNextLine()) {

                String[] cells = sc.nextLine().split(",");

                for (int i = 0; i < numColumns; i++) {

                    BoardCell cell = new BoardCell(tempRow, i);

                    cell.setInitial(cells[i].charAt(0));

                    cell.setRoom(
                            roomMap.get(cells[i].charAt(0)));

                    cell.setIsRoom(
                            roomInitials.contains(cells[i].charAt(0)));

                    if (!roomMap.containsKey(cells[i].charAt(0))) {
                        throw new BadConfigFormatException();
                    }

                    if (cells[i].length() >= 2) {

                        switch (cells[i].charAt(1)) {

                            case '*' -> {
                                cell.setRoomCenter(true);
                                cell.getRoom().setCenterCell(cell);
                            }

                            case '#' -> {
                                cell.setRoomLabel(true);
                                cell.getRoom().setLabelCell(cell);
                            }

                            case '^' -> cell.setDoorDirection(DoorDirection.UP);

                            case '<' -> cell.setDoorDirection(DoorDirection.LEFT);

                            case 'v' -> cell.setDoorDirection(DoorDirection.DOWN);

                            case '>' -> cell.setDoorDirection(DoorDirection.RIGHT);

                            default -> cell.setSecretPassage(
                                    cells[i].charAt(1));
                        }
                    }

                    grid[tempRow][i] = cell;
                }

                tempRow++;
            }

            // On the custom Mario/Clue board, start everyone at
            // the center of the Foyer. Other boards keep their
            // configured starting positions.
            Room foyer = roomMap.get('F');
            BoardCell foyerCenter =
                    (foyer == null) ? null : foyer.getCenterCell();

            if (foyerCenter != null) {

                playerCharacter.setLocation(
                        foyerCenter.getRow(),
                        foyerCenter.getColumn());

                for (ComputerPlayer player : nonPlayerCharacters) {
                    player.setLocation(
                            foyerCenter.getRow(),
                            foyerCenter.getColumn());
                }

            } else {

                playerCharacter.setCurrentCell(
                        grid[playerCharacter.getRow()]
                                [playerCharacter.getColumn()]);

                for (ComputerPlayer player : nonPlayerCharacters) {
                    player.setCurrentCell(
                            grid[player.getRow()]
                                    [player.getColumn()]);
                }
            }

        } catch (BadConfigFormatException e) {
            throw new BadConfigFormatException();
        }
    }

    // Adjacency calculations
    private void calcAdjacencies() {

        Map<Character, BoardCell> centers = new HashMap<>();

        for (BoardCell[] row : grid) {

            for (BoardCell cell : row) {

                if (cell.isRoomCenter()) {
                    centers.put(cell.getInitial(), cell);
                }
            }
        }

        int[][] dirs = {
                {-1, 0},
                {1, 0},
                {0, -1},
                {0, 1}
        };

        for (int r = 0; r < numRows; r++) {

            for (int c = 0; c < numColumns; c++) {

                BoardCell cell = grid[r][c];

                char initial = cell.getInitial();

                if (initial == 'W') {

                    for (int[] d : dirs) {

                        int nr = r + d[0];
                        int nc = c + d[1];

                        if (nr >= 0 && nr < numRows
                                && nc >= 0 && nc < numColumns
                                && grid[nr][nc].getInitial() == 'W') {

                            cell.addAdjacency(grid[nr][nc]);
                        }
                    }

                    if (cell.isDoorway()) {

                        int nr = r;
                        int nc = c;

                        switch (cell.getDoorDirection()) {

                            case UP -> nr--;
                            case DOWN -> nr++;
                            case LEFT -> nc--;
                            case RIGHT -> nc++;
                            default -> {
                            }
                        }

                        if (nr >= 0 && nr < numRows
                                && nc >= 0 && nc < numColumns) {

                            BoardCell center =
                                    centers.get(grid[nr][nc].getInitial());

                            if (center != null) {

                                cell.addAdjacency(center);
                                center.addAdjacency(cell);
                            }
                        }
                    }

                } else if (cell.getSecretPassage() != '\0'
                        && roomInitials.contains(initial)) {

                    BoardCell from = centers.get(initial);

                    BoardCell to =
                            centers.get(cell.getSecretPassage());

                    if (from != null && to != null) {
                        from.addAdjacency(to);
                    }
                }
            }
        }
    }

    // Movement target calculations
    public void calcTargets(BoardCell startCell, int pathlength) {

        if (pathlength < 0) {
            throw new IllegalArgumentException(
                    "Path length cannot be negative");
        }

        targets.clear();

        findTargets(startCell, pathlength,
                new HashSet<>(Set.of(startCell)));
    }

    //Finds valid targets that can be moved too
    //They cant to occupied spaces or spaces that are not highlighted
    private void findTargets(BoardCell currentCell,
                             int remainingSteps,
                             Set<BoardCell> visitedCells) {

        if (remainingSteps == 0) {
            targets.add(currentCell);
            return;
        }

        for (BoardCell adjacentCell : currentCell.getAdjList()) {

            if (visitedCells.contains(adjacentCell)) {
                continue;
            }

            if (adjacentCell.getIsRoom()) {
                targets.add(adjacentCell);
                continue;
            }

            if (adjacentCell.getOccupied()) {
                continue;
            }

            if (remainingSteps == 1) {
                targets.add(adjacentCell);
                continue;
            }

            visitedCells.add(adjacentCell);

            findTargets(adjacentCell,
                    remainingSteps - 1,
                    visitedCells);

            visitedCells.remove(adjacentCell);
        }
    }

    // Deck and card management
    private void DeckSetup() {

        availableDeck = new Card[21];

        System.arraycopy(peopleCards, 0, availableDeck, 0, peopleCards.length);

        for (int i = 0; i < weaponCards.length; i++) {
            availableDeck[i + weaponCards.length + 1] =
                    weaponCards[i];
        }

        for (int i = 0; i < roomCards.length; i++) {
            availableDeck[i + weaponCards.length + peopleCards.length] =
                    roomCards[i];
        }
    }

    public void deal() {

        solution = new Solution(
                peopleCards, roomCards, weaponCards);

        players.clear();

        players.add(playerCharacter);
        players.addAll(nonPlayerCharacters);

        for (Player p : players) {
            p.getHand().clear();
        }

        List<Card> remaining =
                new ArrayList<>(Arrays.asList(availableDeck));

        remaining.remove(solution.getPerson());
        remaining.remove(solution.getWeapon());
        remaining.remove(solution.getRoom());

        Collections.shuffle(remaining);

        int i = 0;

        for (Card c : remaining) {
            players.get(i % players.size()).updateHand(c);
            i++;
        }

        updateOccupancy();
    }

    //Handles the suggestion made by the computer player and the human player to ensure everything is good.
    public Card handleSuggestion(Solution suggestion,
                                 Player suggester) {

        int n = players.size();

        int start = players.indexOf(suggester);

        for (int i = 1; i <= n; i++) {

            Player p = players.get((start + i) % n);

            if (p == suggester) {
                continue;
            }

            Card shown = p.disproveSuggestion(suggestion);

            if (shown != null) {
                suggester.updateSeen(shown, p);
                return shown;
            }
        }

        return null;
    }

    public boolean checkAccusation(Card person,
                                   Card weapon,
                                   Card room) {

        return solution.getPerson().equals(person)
                && solution.getWeapon().equals(weapon)
                && solution.getRoom().equals(room);
    }

    // Board state updates
    public void updateOccupancy() {

        for (BoardCell[] row : grid) {

            for (BoardCell cell : row) {
                cell.setOccupied(false);
            }
        }

        for (Player player : players) {

            BoardCell cell = player.getCurrentCell();

            if (cell != null && !cell.getIsRoom()) {
                cell.setOccupied(true);
            }
        }
    }

    public void clearHighlights() {

        for (BoardCell[] row : grid) {

            for (BoardCell cell : row) {
                cell.setHighlighted(false);
            }
        }
    }

    // Getters
    public BoardCell getCell(int row, int col) {
        return grid[row][col];
    }

    public Set<BoardCell> getTargets() {
        return targets;
    }

    public int getNumRows() {
        return numRows;
    }

    public int getNumColumns() {
        return numColumns;
    }

    public Map<Character, Room> getRoomMap() {
        return roomMap;
    }

    public Room getRoom(char room) {
        return roomMap.get(room);
    }

    public Room getRoom(BoardCell cell) {
        return cell.getRoom();
    }

    public Card[] getPeopleCards() {
        return peopleCards;
    }

    public Card[] getWeaponCards() {
        return weaponCards;
    }

    public Card[] getRoomCards() {
        return roomCards;
    }

    public HumanPlayer getPlayerCharacter() {
        return playerCharacter;
    }

    public Set<ComputerPlayer> getNonPlayerCharacters() {
        return nonPlayerCharacters;
    }

    public Card[] returnDeck() {
        return availableDeck;
    }

    public Solution getSolution() {
        return solution;
    }

    public List<Player> getPlayers() {
        return players;
    }
}
