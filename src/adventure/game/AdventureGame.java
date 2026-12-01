package adventure.game;
import adventure.characters.GameCharacter;
import adventure.combat.Combat;
import adventure.items.*;
import adventure.enchants.*;
import adventure.items.Equipment.*;
import adventure.world.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import adventure.util.GameLogger;

/** handles stage progression, persistent shop stock, gold, and gear */
public class AdventureGame {
    /** selected class */
    private final GameCharacter player; //current hero
    /** enemy decision setting for this run */
    private final boolean intelligentEnemies; //selected from main menu
    /** owned equipment */
    private final Inventory inventory=new Inventory(); //bag and worn gear
    /** run random generator */
    private final Random random=new Random(); //shop and loot rolls
    /** current zone */
    private Stage stage=new Stage(1); //stage tier
    /** active encounter */
    private Combat combat; //null outside battle
    /** encounter reward tier */
    private NodeType encounter; //normal, elite, boss
    /** path progress */
    private int row; //row 0-3
    /** gold balance */
    private int gold; //currency
    /** permanent skill enchantments */
    private final CardEnchantments enchants; //four card slots
    /** reward choices waiting after battle */
    private List<Enchantment> offers=List.of(); //select one then a card
    private int selectedOffer=-1; //chosen enchant, -1 if none
    /** current shop inventory */
    private final ArrayList<Equipment> shopStock=new ArrayList<>(); //stock stays stable until leaving shop
    /** game flags */
    private boolean shopping,finished,won; //shop and end states
    /** creates a run
     * @param player chosen hero
     */
    public AdventureGame(GameCharacter player) { this(player,false); }
    /** creates a run using the selected enemy strategy
     * @param player chosen hero
     * @param intelligentEnemies enables utility-based enemy decisions
     */
    public AdventureGame(GameCharacter player,boolean intelligentEnemies) {
        if(player==null||!player.isAlive()) throw new IllegalArgumentException("Invalid character");
        this.player=player;
        this.intelligentEnemies=intelligentEnemies;
        enchants=new CardEnchantments(player.getMaxResource());
        GameLogger.info("RUN start hero="+player.getName()+" intelligentAI="+intelligentEnemies);
    }
    /** gets available nodes */
    public NodeType[] getOptions() { return stage.getOptions(row); }
    /** selects a node
     * @param choice one-based choice
     * @return result message
     */
    public String chooseNode(int choice) {
        if(finished||combat!=null||shopping||!offers.isEmpty()) {
            GameLogger.warn("NODE rejected: run busy or reward pending");
            return "Finish your enchant reward first.";
        }
        NodeType[] choices=getOptions(); //available paths
        if(choice<1||choice>choices.length) {
            GameLogger.warn("NODE rejected: invalid choice="+choice);
            return "Invalid node. Try again.";
        }
        NodeType type=choices[choice-1]; //selected path
        GameLogger.info("NODE selected stage="+stage.getNumber()+" row="+row+" type="+type);
        switch(type) {
            case ENEMY,ELITE,BOSS -> {
                encounter=type;
                combat=new Combat(player,stage.createEnemy(type),enchants,gold,intelligentEnemies);
                return "Encounter: "+combat.getEnemy().getName()+"!";
            }
            case TREASURE -> {
                int found=player.goldReward(20+stage.getNumber()*10); //gold-find items
                gold+=found;
                GameLogger.info("TREASURE gold="+found+" balance="+gold);
                row++;
                return "You found "+found+" gold.";
            }
            case REST -> {
                int before=player.getHealth(); //hp before rest
                player.heal(20+stage.getNumber()*5);
                row++;
                return "You rested and recovered "+(player.getHealth()-before)+" HP.";
            }
            case SHOP -> {
                shopping=true;
                shopStock.clear();
                shopStock.addAll(EquipmentFactory.shop(stage.getNumber(),random)); //roll only once per visit
                GameLogger.info("SHOP opened stage="+stage.getNumber()+" items="+shopStock.size());
                return "Shopkeeper: buy supplies or equipment.";
            }
        }
        return "Unknown node.";
    }
    /** lists remaining shop inventory */
    public Equipment[] getShopItems() { return shopStock.toArray(Equipment[]::new); }
    /** buys an item and removes it from this shop's stock
     * @param index zero-based remaining stock index
     * @return action result
     */
    public String buyGear(int index) {
        if(!shopping) return "You are not in a shop.";
        if(index<0||index>=shopStock.size()) {
            GameLogger.warn("PURCHASE rejected: invalid item index="+index);
            return "Invalid shop item.";
        }
        Equipment item=shopStock.get(index); //chosen stock
        if(gold<item.getPrice()) {
            GameLogger.warn("PURCHASE rejected: insufficient gold for "+item.getName()+" price="+item.getPrice()+" balance="+gold);
            return "Not enough gold.";
        }
        gold-=item.getPrice();
        inventory.add(item);
        shopStock.remove(index); //no duplicate purchases
        GameLogger.info("PURCHASE gear="+item.getName()+" price="+item.getPrice()+" remainingGold="+gold);
        return "Purchased "+item.getName()+" for "+item.getPrice()+" gold. Open inventory to equip it.";
    }
    /** buys healing without charging on failure */
    public String buySupplies() {
        if(!shopping) return "You are not in a shop.";
        if(gold<15) {
            GameLogger.warn("PURCHASE rejected: insufficient gold for healing");
            return "Not enough gold.";
        }
        if(player.getHealth()==player.getMaxHealth()) return "Health is already full.";
        int before=player.getHealth(); //prior health
        gold-=15;
        player.heal(25);
        GameLogger.info("PURCHASE healing spent=15 healed="+(player.getHealth()-before));
        return "Spent 15 gold and restored "+(player.getHealth()-before)+" HP.";
    }
    /** exits shop and advances stage path */
    public String leaveShop() {
        if(!shopping) return "You are not in a shop.";
        shopping=false;
        shopStock.clear();
        row++;
        GameLogger.info("SHOP closed row="+row);
        return "You leave the shop.";
    }
    /** equips bag item outside battle
     * @param index bag index
     * @return result
     */
    public String equipItem(int index) {
        if(combat!=null||shopping||finished) return "Manage equipment from the map.";
        String result=inventory.equip(index,player); //equip outcome
        GameLogger.info("EQUIPMENT "+result);
        return result;
    }
    /** removes item outside battle
     * @param slot slot index
     * @return result
     */
    public String unequipItem(int slot) {
        if(combat!=null||shopping||finished) return "Manage equipment from the map.";
        String result=inventory.unequip(slot,player); //unequip outcome
        GameLogger.info("EQUIPMENT "+result);
        return result;
    }
    /** resolves battle and grants gold/elite loot
     * @return win/loss message
     */
    public String resolveBattle() {
        if(combat==null||!combat.isOver()) return "The battle is still ongoing.";
        combat=null;
        if(!player.isAlive()) {
            finished=true;
            GameLogger.info("RUN defeated stage="+stage.getNumber()+" enemy="+encounter);
            return "Defeat! Your adventure ends in "+stage.getName()+".";
        }
        int base=(encounter==NodeType.ELITE?35:encounter==NodeType.BOSS?45:15)+stage.getNumber()*5; //base gold
        int reward=player.goldReward(base); //gold bonuses apply to rewards
        gold+=reward;
        GameLogger.info("COMBAT victory stage="+stage.getNumber()+" encounter="+encounter+" gold="+reward);
        offers=EnchantFactory.offer(encounter,random,enchants,player.getAbilities()); //one reward per victory
        selectedOffer=-1;
        String extra=""; //elite loot details
        if(encounter==NodeType.ELITE) {
            Rarity floor=stage.getNumber()==3?Rarity.EPIC:Rarity.RARE; //guaranteed higher quality
            Equipment drop=EquipmentFactory.roll(Slot.RING,stage.getNumber(),random,floor); //elite ring
            inventory.add(drop);
            extra=" Elite drop: "+drop.getName()+" ["+drop.getRarity()+"].";
        }
        if(encounter==NodeType.BOSS) {
            if(stage.getNumber()==3) {
                won=true;
                finished=true;
                GameLogger.info("RUN completed all stages hero="+player.getName());
                return "Victory! You defeated the Undead King and completed the adventure! +"+reward+" gold.";
            }
            String cleared=stage.getName(); //completed zone
            stage=new Stage(stage.getNumber()+1);
            row=0;
            return "Boss defeated! +"+reward+" gold. Cleared "+cleared+". Next: "+stage.getName()+".";
        }
        row++;
        return "Enemy defeated! Collected "+reward+" gold."+extra;
    }
    /** gets permanent skill enchants */
    public CardEnchantments getEnchants() { return enchants; }
    /** gets post-combat reward choices */
    public List<Enchantment> getEnchantOffers() { return offers; }
    /** gets selected offer index */
    public int getSelectedEnchantOffer() { return selectedOffer; }
    /** chooses one enchant before selecting its destination card
     * @param index offered reward index
     * @return next step
     */
    public String selectEnchant(int index) {
        if(index<0||index>=offers.size()) return "Invalid enchant choice.";
        selectedOffer=index;
        GameLogger.info("ENCHANT selected="+offers.get(index).name()+" rarity="+offers.get(index).rarity());
        return "Select a card for "+offers.get(index).name()+".";
    }
    /** returns to reward choices before binding */
    public String backToEnchantChoices() {
        selectedOffer=-1;
        return "Choose an enchant reward.";
    }
    /** checks whether selected reward fits a target card
     * @param cardIndex ability slot
     * @return true when eligible
     */
    public boolean canBindSelected(int cardIndex) {
        if(selectedOffer<0||selectedOffer>=offers.size()||cardIndex<0||cardIndex>=player.getAbilities().length) return false;
        return enchants.canBind(cardIndex,player.getAbilities()[cardIndex],offers.get(selectedOffer));
    }
    /** attaches the chosen enchant and closes the reward screen
     * @param cardIndex target card
     * @return status message
     */
    public String bindSelectedEnchant(int cardIndex) {
        if(!canBindSelected(cardIndex)) return "That card cannot accept this enchant.";
        Enchantment chosen=offers.get(selectedOffer); //permanent reward
        enchants.bind(cardIndex,player.getAbilities()[cardIndex],chosen);
        GameLogger.info("ENCHANT bound="+chosen.name()+" rarity="+chosen.rarity()+" card="+player.getAbilities()[cardIndex].name());
        offers=List.of();
        selectedOffer=-1;
        return "Added "+chosen.name()+" to "+player.getAbilities()[cardIndex].name()+".";
    }
    /** passes up an optional reward */
    public String skipEnchant() {
        offers=List.of();
        selectedOffer=-1;
        GameLogger.info("ENCHANT reward skipped");
        return "Skipped the enchant reward.";
    }
    /** accessors */
    public GameCharacter getPlayer() { return player; }
    /** gets inventory */
    public Inventory getInventory() { return inventory; }
    /** gets zone */
    public Stage getStage() { return stage; }
    /** gets active combat */
    public Combat getCombat() { return combat; }
    /** gets row */
    public int getRow() { return row; }
    /** gets gold */
    public int getGold() { return gold; }
    /** checks shop */
    public boolean isShopping() { return shopping; }
    /** checks run ended */
    public boolean isFinished() { return finished; }
    /** checks victory */
    public boolean hasWon() { return won; }
}





