package adventure.items;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import adventure.characters.GameCharacter;

/** stores carried and equipped gear; recalculates worn bonuses */
public class Inventory {
    /** carried unequipped items */
    private final ArrayList<Equipment> bag=new ArrayList<>(); //inventory list
    /** equipped slots */
    private final EnumMap<Equipment.Slot,Equipment> equipped=new EnumMap<>(Equipment.Slot.class); //worn items
    /** creates inventory */
    public Inventory() {}
    /** collects an item
     * @param item new gear
     */
    public void add(Equipment item) {
        if(item==null) throw new IllegalArgumentException("Missing item");
        bag.add(item);
    }
    /** equips a bag item and returns replaced gear to inventory
     * @param index bag position
     * @param player owner
     * @return action message
     */
    public String equip(int index,GameCharacter player) {
        if(index<0||index>=bag.size()) return "Invalid inventory item.";
        Equipment next=bag.remove(index); //selected gear
        Equipment old=equipped.put(next.getSlot(),next); //replaced gear
        if(old!=null) bag.add(old);
        player.setEquipment(equipped.values()); //recompute all bonuses once
        return "Equipped "+next.getName()+".";
    }
    /** removes worn item and recalculates effects
     * @param slotIndex slot index
     * @param player owner
     * @return action message
     */
    public String unequip(int slotIndex,GameCharacter player) {
        Equipment.Slot[] slots=Equipment.Slot.values(); //wearable slots
        if(slotIndex<0||slotIndex>=slots.length) return "Invalid equipment slot.";
        Equipment old=equipped.remove(slots[slotIndex]); //unequipped item
        if(old==null) return "That slot is empty.";
        bag.add(old);
        player.setEquipment(equipped.values()); //remove its bonuses
        return "Unequipped "+old.getName()+".";
    }
    /** returns immutable bag view */
    public List<Equipment> getItems() { return List.copyOf(bag); }
    /** returns worn item for one slot
     * @param slot equipment location
     * @return item or null
     */
    public Equipment getEquipped(Equipment.Slot slot) { return equipped.get(slot); }
    /** displays worn gear and bag in console */
    public String describe() {
        StringBuilder msg=new StringBuilder("\nEquipped gear:\n"); //console summary
        Equipment.Slot[] slots=Equipment.Slot.values();
        for(int i=0;i<slots.length;i++) {
            Equipment item=equipped.get(slots[i]);
            msg.append("U").append(i+1).append(") ").append(slots[i]).append(": ").append(item==null?"Empty":item).append("\n");
        }
        msg.append("Inventory:\n");
        if(bag.isEmpty()) msg.append("(empty)\n");
        for(int i=0;i<bag.size();i++) msg.append(i+1).append(") ").append(bag.get(i)).append("\n");
        return msg.toString();
    }
}


