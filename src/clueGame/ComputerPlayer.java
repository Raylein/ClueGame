package clueGame;

import java.util.*;

public class ComputerPlayer extends Player {
    public ComputerPlayer(String name, String color, int row, int column) {
        super(name, color, row, column);
    }

    public Solution createSuggestion(Card[] players, Card[] rooms, Card[] weapons) {
        Room thisRoom = currentCell.getRoom();
        Card room = null;
        for (Card card : rooms) {
            if (thisRoom.getName().equals(card.getCardName())) {
                room = card;
            }
        }
        Set<Card> play = new HashSet<>();
        for (Card card : players) {
            if (!seen.contains(card)) {
                play.add(card);
            }
        }

        Card[] Play = play.toArray(new Card[0]);
        Card player = Play[new Random().nextInt(Play.length)];

        Set<Card> weap = new HashSet<>();
        for (Card card : weapons) {
            if (!seen.contains(card)) {
                weap.add(card);
            }
        }

        Card[] Weap = weap.toArray(new Card[0]);
        Card weapon = Weap[new Random().nextInt(Weap.length)];

        return new Solution(player, room, weapon);
    }

    public BoardCell selectTarget(BoardCell[] targets, Card[] roomDeck) {

        if (targets == null || targets.length == 0) {
            return null;
        }

        List<BoardCell> unseenRooms = new ArrayList<>();

        // Find rooms among the available targets that have not been seen.
        for (BoardCell target : targets) {

            if (target == null || !target.getIsRoom()
                    || target.getRoom() == null) {
                continue;
            }

            boolean alreadySeen = false;

            for (Card card : seen) {
                if (card.getType() == CardType.ROOM
                        && card.getCardName().equals(
                        target.getRoom().getName())) {
                    alreadySeen = true;
                    break;
                }
            }

            if (!alreadySeen) {
                unseenRooms.add(target);
            }
        }

        // Prefer an unseen room if one is available.
        if (!unseenRooms.isEmpty()) {
            return unseenRooms.get(
                    new Random().nextInt(unseenRooms.size()));
        }

        // Only stay in the current room if it is actually a valid target.
        if (currentCell != null
                && currentCell.getIsRoom()
                && Arrays.asList(targets).contains(currentCell)) {

            boolean currentRoomSeen = false;

            for (Card card : seen) {
                if (card.getType() == CardType.ROOM
                        && card.getCardName().equals(
                        currentCell.getRoom().getName())) {
                    currentRoomSeen = true;
                    break;
                }
            }

            if (!currentRoomSeen) {
                return currentCell;
            }
        }

        // If there are no unseen rooms, choose from the supplied targets.
        return targets[new Random().nextInt(targets.length)];
    }

    // Returns an accusation if exactly one unknown card remains in each category, else null.
    public Solution createAccusation(Card[] people, Card[] rooms, Card[] weapons) {
        Card person = onlyUnknown(people);
        Card room = onlyUnknown(rooms);
        Card weapon = onlyUnknown(weapons);
        if (person == null || room == null || weapon == null) {
            return null;
        }
        return new Solution(person, room, weapon);
    }

    private Card onlyUnknown(Card[] deck) {
        Card found = null;
        for (Card c : deck) {
            if (seen.contains(c) || hand.contains(c)) {
                continue;
            }
            if (found != null) {
                return null;
            }
            found = c;
        }
        return found;
    }
}
