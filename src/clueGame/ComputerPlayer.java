package clueGame;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.List;
import java.util.ArrayList;

public class ComputerPlayer extends Player{
    public ComputerPlayer(String name, String color, int row, int column) {
        super(name, color, row, column);
    }

    public Solution createSuggestion(Card[] players, Card[] rooms, Card[] weapons){
        Room thisRoom = currentCell.getRoom();
        Card room = null;
        for(Card card : rooms){
            if(thisRoom.getName().equals(card.getCardName())){
                room = card;
            }
        }
        Set<Card> play = new HashSet<>();
        for(Card card : players){
            if(!seen.contains(card)){
                play.add(card);
            }
        }

        Card[] Play = play.toArray(new Card[0]);
        Card player = Play[new Random().nextInt(Play.length)];

        Set<Card> weap = new HashSet<>();
        for(Card card : weapons){
            if(!seen.contains(card)){
                weap.add(card);
            }
        }

        Card[] Weap = weap.toArray(new Card[0]);
        Card weapon = Weap[new Random().nextInt(Weap.length)];

        return new Solution(player,room,weapon);
    }

    public BoardCell selectTarget(BoardCell[] targets, Card[] roomDeck) {

        List<BoardCell> unseenRooms = new ArrayList<>();

        // Find unseen rooms among the targets
        for (BoardCell target : targets) {

            if (!target.getIsRoom()) {
                continue;
            }

            boolean alreadySeen = false;

            for (Card card : seen) {
                if (card.getType() == CardType.ROOM &&
                        card.getCardName().equals(target.getRoom().getName())) {
                    alreadySeen = true;
                    break;
                }
            }

            if (!alreadySeen) {
                unseenRooms.add(target);
            }
        }

        // If unseen rooms exist, randomly select one
        if (!unseenRooms.isEmpty()) {
            return unseenRooms.get(
                    new Random().nextInt(unseenRooms.size()));
        }

        // Check current room only if currentCell exists
        if (currentCell != null && currentCell.getIsRoom()) {

            boolean currentRoomSeen = false;

            for (Card card : seen) {
                if (card.getType() == CardType.ROOM &&
                        card.getCardName().equals(
                                currentCell.getRoom().getName())) {
                    currentRoomSeen = true;
                    break;
                }
            }

            // Stay in current room if it hasn't been seen
            if (!currentRoomSeen) {
                return currentCell;
            }
        }

        // Otherwise randomly select from all targets
        return targets[new Random().nextInt(targets.length)];
    }
}
