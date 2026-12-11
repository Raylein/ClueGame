package clueGame.screen;

import clueGame.Card;
import clueGame.CardType;
import clueGame.Player;

import javax.swing.*;
import java.awt.*;
import java.util.Map;
import java.util.Set;

public class ClueCardPanel extends JPanel {
    private final JPanel peopleInHand;
    private final JPanel peopleSeen;
    private final JPanel roomsInHand;
    private final JPanel roomsSeen;
    private final JPanel weaponsInHand;
    private final JPanel weaponsSeen;

    //Start of the card panel used in the actual CLueGame panel.
    public ClueCardPanel() {
        setLayout(new GridLayout(3, 1, 0, 5));
        setBorder(BorderFactory.createTitledBorder("Known Cards"));

        peopleInHand = new JPanel();
        peopleSeen = new JPanel();
        roomsInHand = new JPanel();
        roomsSeen = new JPanel();
        weaponsInHand = new JPanel();
        weaponsSeen = new JPanel();

        add(buildSection("People", peopleInHand, peopleSeen));
        add(buildSection("Rooms", roomsInHand, roomsSeen));
        add(buildSection("Weapons", weaponsInHand, weaponsSeen));

        // start out empty
        updatePanels(null);
    }

    // Builds one titled section containing "In Hand:" and "Seen:" areas

    private JPanel buildSection(String title, JPanel inHand, JPanel seen) {
        JPanel section = new JPanel(new GridLayout(0, 1));
        section.setBorder(BorderFactory.createTitledBorder(title));

        inHand.setLayout(new GridLayout(0, 1));
        seen.setLayout(new BoxLayout(seen, BoxLayout.Y_AXIS));

        JScrollPane seenScroll = new JScrollPane(seen);
        seenScroll.setVerticalScrollBarPolicy(
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        seenScroll.setHorizontalScrollBarPolicy(
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        // Keep the hand area compact.
        section.add(new JLabel("In Hand:"));
        section.add(inHand);

        section.add(new JLabel("Seen:"));
        section.add(seenScroll);

        return section;
    }


    // Refreshes every area from the given player's hand and seen cards
    public void updatePanels(Player player) {
        Set<Card> hand = (player == null) ? Set.of() : player.getHand();

        fill(peopleInHand, hand, CardType.PERSON);
        fill(roomsInHand, hand, CardType.ROOM);
        fill(weaponsInHand, hand, CardType.WEAPON);

        fillSeen(peopleSeen, player, CardType.PERSON);
        fillSeen(roomsSeen, player, CardType.ROOM);
        fillSeen(weaponsSeen, player, CardType.WEAPON);

        revalidate();
        repaint();
    }

    //Fills in all the seen cards that the player has.
    private void fillSeen(JPanel panel, Player player, CardType type) {
        panel.removeAll();
        boolean any = false;

        if (player != null) {
            for (Map.Entry<Card, Player> entry : player.getSeenBy().entrySet()) {
                Card card = entry.getKey();
                Player owner = entry.getValue();

                if (card.getType() == type) {
                    JTextField field = makeField(card.getCardName());
                    field.setBackground(getPlayerColor(owner.getColor()));

                    panel.add(field);
                    any = true;
                }
            }
        }

        if (!any) {
            panel.add(makeField("None"));
        }
    }

    //Get the color of the player to set them apart
    private Color getPlayerColor(String color) {
        if (color == null) {
            return Color.WHITE;
        }

        switch (color.toLowerCase()) {
            case "green":
                return Color.GREEN;
            case "pink":
                return Color.PINK;
            case "purple":
                return new Color(128, 0, 128);
            case "red":
                return Color.RED;
            case "white":
                return Color.LIGHT_GRAY;
            case "yellow":
                return Color.YELLOW;
            default:
                return Color.WHITE;
        }
    }

    // Replaces the contents of one area with a text field per matching card, or "None"
    private void fill(JPanel panel, Set<Card> cards, CardType type) {
        panel.removeAll();
        boolean any = false;

        for (Card c : cards) {
            if (c.getType() == type) {
                panel.add(makeField(c.getCardName()));
                any = true;
            }
        }

        if (!any) {
            panel.add(makeField("None"));
        }
    }

    //Simply makes the text field so they can read.
    private JTextField makeField(String text) {
        JTextField field = new JTextField(text);
        field.setEditable(false);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                field.getPreferredSize().height));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        return field;
    }

}
