package adventure.gui;
import adventure.characters.GameCharacter;
import adventure.game.AdventureGame;
import adventure.items.Equipment;
import adventure.enchants.Enchantment;
import adventure.characters.Ability;
import adventure.world.NodeType;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.List;
import javax.swing.*;

/** connects graphical exploration, shop, inventory, and combat */
public class AdventurePanel extends JPanel {
    /** current run */
    private final AdventureGame game; //phase 1 backend
    /** main menu action */
    private final Runnable exit; //navigation callback
    /** reusable combat screen */
    private final CombatPanel battlePanel; //fight display
    /** inventory screen flag */
    private boolean inventoryOpen; //true while viewing bag
    /** reusable non-combat screen to avoid rebuild flicker */
    private final JPanel menuColumn; //same menu container after every click
    private final JScrollPane menuScroll; //keeps viewport and layout stable
    private final JLabel status; //updates feedback without replacing screen

    /** starts gui for selected hero
     * @param game existing adventure run
     * @param exit returns to main menu
     * @param testingCards whether to show test controls
     */
    public AdventurePanel(AdventureGame game,Runnable exit,boolean testingCards) {
        this.game=game;
        this.exit=exit;
        battlePanel=new CombatPanel(testingCards); //uses options setting
        setLayout(new BorderLayout(12,12));
        setBackground(new Color(23,27,39));
        setBorder(BorderFactory.createEmptyBorder(18,22,18,22));
        menuColumn=column(); //create the menu once, not on every click
        JPanel holder=new JPanel(new GridBagLayout()); //centered menu holder
        holder.setBackground(getBackground());
        holder.add(menuColumn);
        menuScroll=new JScrollPane(holder); //stable viewport prevents flashing
        menuScroll.setBorder(null);
        menuScroll.getViewport().setBackground(getBackground());
        menuScroll.getViewport().addComponentListener(new ComponentAdapter() {
            /** scales controls when the viewport changes */
            @Override public void componentResized(ComponentEvent e) { resizeColumn(menuColumn,menuScroll); }
        });
        status=label("",15); //persistent feedback row
        status.setHorizontalAlignment(SwingConstants.CENTER);
        refresh("Choose a location to visit.");
    }
    /** creates readable screen label
     * @param text caption
     * @param size font size
     * @return label
     */
    private JLabel label(String text,int size) {
        JLabel label=new JLabel(text); //display caption
        label.setFont(new Font("SansSerif",Font.BOLD,size));
        label.setForeground(Color.WHITE);
        label.setAlignmentX(Component.CENTER_ALIGNMENT);
        label.putClientProperty("baseSize",size); //original title size
        return label;
    }
    /** creates stack for menu buttons
     * @return centered column
     */
    private JPanel column() {
        JPanel panel=new JPanel(); //vertical button stack
        panel.setLayout(new BoxLayout(panel,BoxLayout.Y_AXIS));
        panel.setBackground(new Color(35,41,57));
        panel.setBorder(BorderFactory.createEmptyBorder(24,36,24,36));
        return panel;
    }
    /** adds a clickable menu action
     * @param panel target column
     * @param text button caption
     * @param action action on click
     */
    private void addButton(JPanel panel,String text,Runnable action) {
        JButton button=new JButton(text); //menu action
        button.setAlignmentX(Component.CENTER_ALIGNMENT);
        button.setPreferredSize(new Dimension(430,46));
        button.setMaximumSize(new Dimension(430,46));
        button.setFont(new Font("SansSerif",Font.PLAIN,16));
        button.addActionListener(e->action.run());
        panel.add(Box.createVerticalStrut(12));
        panel.add(button);
    }
    /** presents selected menu and last result
     * @param message latest result or error
     */
    private void refresh(String message) {
        SoundManager.playMusic(game.getCombat()==null?"exploration":"battle"); //switch only at battle boundaries
        if(game.getCombat()!=null) {
            if(battlePanel.getParent()!=this) {
                removeAll(); //switch from menu to combat only once
                add(battlePanel,BorderLayout.CENTER);
            }
            battlePanel.start(game.getCombat(),game.getStage().getName(),()->refresh(game.resolveBattle()),exit);
        } else {
            if(menuScroll.getParent()!=this) {
                removeAll(); //switch back from combat only when necessary
                add(menuScroll,BorderLayout.CENTER);
                add(status,BorderLayout.SOUTH);
            }
            menuColumn.removeAll(); //update contents within the same scroll viewport
            if(!game.getEnchantOffers().isEmpty()) showEnchantReward(menuColumn);
            else if(game.isFinished()) showResult(menuColumn);
            else if(game.isShopping()) showShop(menuColumn);
            else if(inventoryOpen) showInventory(menuColumn);
            else showMap(menuColumn);
            status.setText(message);
            resizeColumn(menuColumn,menuScroll); //size before painting, not on a later event
            menuColumn.revalidate();
            menuColumn.repaint();
        }
        revalidate();
        repaint();
    }
    /** adjusts exploration, shop, and inventory controls to window size
     * @param panel currently displayed menu
     * @param scroll container holding the menu
     */
    private void resizeColumn(JPanel panel,JScrollPane scroll) {
        Dimension view=scroll.getViewport().getExtentSize(); //available screen space
        if(view.width<100||view.height<100) {
            view=new Dimension(getWidth()-44,getHeight()-36); //initial size before first layout
        }
        if(view.width<100||view.height<100) return;
        double scale=Math.max(1,Math.min(1.6,Math.min(view.width/1100.0,view.height/700.0))); //menu scale
        int width=Math.min(view.width-85,(int)Math.round(430*scale)); //button width
        int height=(int)Math.round(46*scale); //button height
        for(Component c:panel.getComponents()) {
            if(c instanceof ItemTile||c instanceof EnchantTile) {
                Dimension d=new Dimension(Math.min(view.width-65,(int)Math.round(560*scale)),(int)Math.round(90*scale)); //larger item card
                ((JComponent)c).setPreferredSize(d);
                ((JComponent)c).setMaximumSize(d);
            } else if(c instanceof JButton button) {
                Dimension d=new Dimension(width,height); //one consistent button size
                button.setPreferredSize(d);
                button.setMaximumSize(d);
                button.setFont(new Font("SansSerif",Font.PLAIN,(int)Math.round(16*scale)));
            } else if(c instanceof JLabel label) {
                int base=(int)label.getClientProperty("baseSize"); //original label size
                label.setFont(label.getFont().deriveFont((float)(base*scale)));
            } else if(c instanceof JTextArea area) {
                area.setFont(new Font("Monospaced",Font.PLAIN,(int)Math.round(14*scale)));
                area.setMaximumSize(new Dimension(Math.max(200,width),240));
            }
        }
        panel.revalidate();
        panel.repaint();
    }
    /** shows paths and run information
     * @param panel target column
     */
    private void showMap(JPanel panel) {
        GameCharacter hero=game.getPlayer(); //selected hero
        panel.add(label(game.getStage().getName()+"  |  Path "+(game.getRow()+1)+"/4",27));
        panel.add(Box.createVerticalStrut(12));
        panel.add(label(hero.getName()+"  |  HP "+hero.getHealth()+"/"+hero.getMaxHealth()+"  |  Gold "+game.getGold(),18));
        NodeType[] choices=game.getOptions(); //valid nodes
        for(int i=0;i<choices.length;i++) {
            int selected=i+1; //one-based option
            addButton(panel,choices[i].getLabel(),()->{
                SoundManager.effect("ZoneMovement");
                refresh(game.chooseNode(selected));
            });
        }
        addButton(panel,"Inventory / Equipment",()->{
            SoundManager.effect("ClickSound");
            inventoryOpen=true;
            refresh("Manage your equipment.");
        });
        addButton(panel,"Main Menu",exit);
    }
    /** adds an illustrated item purchase/equip button
     * @param panel target menu
     * @param item displayed gear
     * @param actionLabel click action text
     * @param action button callback
     */
    private void itemButton(JPanel panel,Equipment item,String actionLabel,Runnable action) {
        ItemTile tile=new ItemTile(item,actionLabel,action); //rarity-colored item tile
        panel.add(Box.createVerticalStrut(12));
        panel.add(tile);
    }
    /** shows persistent shop stock with rarity icons and effects
     * @param panel target column
     */
    private void showShop(JPanel panel) {
        panel.add(label("Shop  |  Gold: "+game.getGold(),27));
        panel.add(Box.createVerticalStrut(10));
        panel.add(label("HP: "+game.getPlayer().getHealth()+"/"+game.getPlayer().getMaxHealth(),17));
        addButton(panel,"Healing Supplies (+25 HP) - 15 gold",()->{
            String result=game.buySupplies(); //backend purchase
            SoundManager.effect(result.startsWith("Spent ")?"PurchaseItem":"CantDoSomething");
            refresh(result);
        });
        Equipment[] stock=game.getShopItems(); //remaining persistent stock
        if(stock.length==0) panel.add(label("All equipment sold out.",17));
        for(int i=0;i<stock.length;i++) {
            int index=i; //stock index
            Equipment item=stock[i]; //item to display
            itemButton(panel,item,"Buy - "+item.getPrice()+" gold",()->{
                String result=game.buyGear(index); //backend purchase
                SoundManager.effect(result.startsWith("Purchased ")?"PurchaseItem":"CantDoSomething");
                refresh(result);
            });
        }
        addButton(panel,"Leave Shop",()->{
            SoundManager.effect("ZoneMovement");
            refresh(game.leaveShop());
        });
    }
    /** shows equipped slots and illustrated bag items
     * @param panel target column
     */
    private void showInventory(JPanel panel) {
        panel.add(label("Inventory / Equipment",27));
        panel.add(Box.createVerticalStrut(12));
        panel.add(label("Equipped Gear",19));
        Equipment.Slot[] slots=Equipment.Slot.values(); //wear slots
        for(int i=0;i<slots.length;i++) {
            int index=i; //unequip target
            Equipment worn=game.getInventory().getEquipped(slots[i]); //worn item
            if(worn==null) addButton(panel,slots[i]+" - Empty",()->status.setText("That slot is empty."));
            else itemButton(panel,worn,"Unequip",()->{
                String result=game.unequipItem(index); //backend unequip
                SoundManager.effect(result.startsWith("Unequipped ")?"EquipOff":"CantDoSomething");
                refresh(result);
            });
        }
        panel.add(Box.createVerticalStrut(18));
        panel.add(label("Carried Gear",19));
        List<Equipment> bag=game.getInventory().getItems(); //unequipped items
        if(bag.isEmpty()) panel.add(label("Bag is empty",15));
        for(int i=0;i<bag.size();i++) {
            int index=i; //bag position
            Equipment item=bag.get(i); //carried gear
            itemButton(panel,item,"Equip",()->{
                String result=game.equipItem(index); //backend equip
                SoundManager.effect(result.startsWith("Equipped ")?"EquipOn":"CantDoSomething");
                refresh(result);
            });
        }
        addButton(panel,"Back to Map",()->{
            SoundManager.effect("ClickSound");
            inventoryOpen=false;
            refresh("Returned to map.");
        });
    }
    /** displays post-fight enchant choices then card binding
     * @param panel reward menu container
     */
    private void showEnchantReward(JPanel panel) {
        panel.add(label("ENCHANT REWARD",28));
        panel.add(Box.createVerticalStrut(12));
        panel.add(label("Choose one enchant, then choose a card (max 2 per card)",16));
        if(game.getSelectedEnchantOffer()<0) {
            List<Enchantment> options=game.getEnchantOffers(); //three offered modifiers
            for(int i=0;i<options.size();i++) {
                int index=i; //fixed selection index
                EnchantTile tile=new EnchantTile(options.get(i),()->{
                    SoundManager.effect("ClickSound");
                    refresh(game.selectEnchant(index));
                });
                panel.add(Box.createVerticalStrut(12));
                panel.add(tile);
            }
        } else {
            Enchantment selected=game.getEnchantOffers().get(game.getSelectedEnchantOffer()); //chosen modifier
            panel.add(Box.createVerticalStrut(12));
            panel.add(label(selected.rarity()+" "+selected.name()+" - "+selected.description(),16));
            panel.add(Box.createVerticalStrut(12));
            JPanel row=new JPanel(new FlowLayout(FlowLayout.CENTER,9,5)); //four existing ability cards
            row.setOpaque(false);
            row.setAlignmentX(Component.CENTER_ALIGNMENT);
            row.setPreferredSize(new Dimension(570,190));
            row.setMaximumSize(new Dimension(570,190));
            Ability[] cards=game.getPlayer().getAbilities(); //class ability list
            for(int i=0;i<cards.length;i++) {
                int index=i; //card to enchant
                AbilityCard card=new AbilityCard(cards[i],game.getPlayer(),game.getEnchants(),index,game.getGold(),()->{
                    SoundManager.effect("EquipOn");
                    refresh(game.bindSelectedEnchant(index));
                });
                card.setPreferredSize(new Dimension(124,174));
                card.setEnabled(game.canBindSelected(index)); //full/ineligible cards cannot bind
                row.add(card);
            }
            panel.add(row);
            addButton(panel,"Choose a different enchant",()->{
                SoundManager.effect("ClickSound");
                refresh(game.backToEnchantChoices());
            });
        }
        addButton(panel,"Skip enchant",()->refresh(game.skipEnchant()));
    }
    /** displays final outcome
     * @param panel target column
     */
    private void showResult(JPanel panel) {
        panel.add(label(game.hasWon()?"VICTORY!":"DEFEAT",36));
        panel.add(Box.createVerticalStrut(15));
        panel.add(label(game.hasWon()?"You cleared all three stages.":"Your adventure has ended.",20));
        addButton(panel,"Main Menu",exit);
    }
}







