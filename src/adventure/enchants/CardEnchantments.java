package adventure.enchants;
import adventure.characters.Ability;
import adventure.characters.GameCharacter;
import adventure.enchants.Enchantment.Type;
import java.util.ArrayList;
import java.util.List;

/** stores at most two enchants per card and computes their combined effects */
public class CardEnchantments {
    /** permanent modifiers on the four ability slots */
    private final List<List<Enchantment>> slots=new ArrayList<>(); //per-card enchants
    /** resource ceiling for this character */
    private final int resourceCap; //prevents impossible surge costs
    /** creates default unenchanted slots */
    public CardEnchantments() { this(100); }
    /** creates four card slots with their owner's resource cap
     * @param cap maximum available class resource
     */
    public CardEnchantments(int cap) {
        resourceCap=Math.max(1,cap);
        for(int i=0;i<4;i++) slots.add(new ArrayList<>());
    }
    /** immutable view of selected card enchants
     * @param index card slot
     * @return enchant list
     */
    public List<Enchantment> get(int index) { return List.copyOf(slots.get(index)); }
    /** counts remaining enchant capacity */
    public boolean hasSpace() { return slots.stream().anyMatch(list->list.size()<2); }
    /** checks slot capacity and type applicability
     * @param index ability slot
     * @param ability base ability
     * @param enchant offered modifier
     * @return true if enchant can bind
     */
    public boolean canBind(int index,Ability ability,Enchantment enchant) {
        if(index<0||index>=slots.size()||ability==null||enchant==null||slots.get(index).size()>=2) return false;
        return switch(enchant.type()) {
            case DAMAGE -> ability.damage()>0;
            case SURGE -> {
                int prior=slots.get(index).stream().filter(e->e.type()==Type.SURGE).mapToInt(Enchantment::value).sum(); //stacked surcharge
                yield ability.damage()>0&&ability.resourceCost()>0&&
                    Math.round(ability.resourceCost()*(100+prior+enchant.value())/100f)<=resourceCap;
            }
            case AP_REDUCE -> ability.apCost()-slots.get(index).stream().filter(e->e.type()==Type.AP_REDUCE).count()>1
                &&slots.get(index).stream().noneMatch(e->e.type()==Type.FREE_ONCE);
            case FREE_ONCE -> slots.get(index).stream().noneMatch(e->e.type()==Type.FREE_ONCE||e.type()==Type.AP_REDUCE);
            default -> true;
        };
    }
    /** permanently binds a selected enchant
     * @param index ability slot
     * @param ability base ability
     * @param enchant selected modifier
     * @return true if added
     */
    public boolean bind(int index,Ability ability,Enchantment enchant) {
        if(!canBind(index,ability,enchant)) return false;
        slots.get(index).add(enchant);
        return true;
    }
    /** projected stats for one card activation
     * @param ap single activation ap cost
     * @param resource resource cost paid once
     * @param damage damage per cast after gear
     * @param block block per cast after gear
     * @param healing heal per cast
     * @param gain resource gained per cast after gear
     * @param casts number of consecutive casts
     * @param once true if zero cost is restricted to once a turn
     */
    public record Values(int ap,int resource,int damage,int block,int healing,int gain,int casts,boolean once) {}
    /** calculates effects once for both backend and GUI
     * @param index card slot
     * @param ability base card
     * @param hero player equipment and power
     * @param gold saved gold in current run
     * @return modified card effects
     */
    public Values values(int index,Ability ability,GameCharacter hero,int gold) {
        int ap=ability.apCost(),cost=ability.resourceCost(); //original costs
        int damage=ability.damage()>0?ability.damage()+hero.getPower():0; //raw class damage
        int block=ability.block(),gain=ability.gain(); //original block and resource
        int damagePercent=0,surgePercent=0,casts=1; //stacking special modifiers
        boolean once=false; //zero-ap once/turn mode
        for(Enchantment enchant:get(index)) {
            switch(enchant.type()) {
                case RESOURCE -> gain+=enchant.value();
                case DAMAGE -> damagePercent+=enchant.value();
                case REPEAT -> casts++;
                case BLOCK -> block+=enchant.value();
                case SURGE -> surgePercent+=enchant.value();
                case AP_REDUCE -> ap=Math.max(1,ap-1);
                case FREE_ONCE -> once=true;
                case GOLD_DAMAGE -> damage+=Math.max(0,gold)/15;
            }
        }
        if(once) ap=0;
        if(damage>0) damage=hero.outgoingDamage(Math.max(1,Math.round(damage*(100+damagePercent+surgePercent)/100f)));
        if(block>0) block=hero.blockAmount(block);
        if(gain>0) gain=hero.resourceGainAmount(gain);
        if(cost>0&&surgePercent>0) cost=Math.max(1,Math.round(cost*(100+surgePercent)/100f));
        return new Values(ap,cost,damage,block,ability.heal()>0?ability.heal()+hero.getPower()/2:0,gain,casts,once);
    }
}
