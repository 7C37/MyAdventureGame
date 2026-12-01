package adventure.characters;
import adventure.items.Equipment;
import adventure.items.Equipment.Modifier;
import adventure.items.Equipment.Stat;
import java.util.Collection;
import java.util.EnumMap;

/** shared class stats and recalculated equipment modifiers */
public abstract class GameCharacter {
    /** base character data */
    private final String name; //class name
    private int baseHealth; //health cap before equipment
    private int maxHealth,health; //current hp and cap
    private int defense; //legacy flat defense
    private int maxResource,resource; //class resource
    private int resourceGain; //legacy resource bonus
    private int baseAP,maxAP,ap; //turn action points
    /** equipped bonuses separated by flat and percent */
    private final EnumMap<Stat,int[]> bonuses=new EnumMap<>(Stat.class); //stat to [flat,percent]
    /** creates a class with its starting statistics
     * @param name class name
     * @param hp starting health
     * @param res resource cap
     * @param startRes initial resource
     * @param ap initial action points
     */
    protected GameCharacter(String name,int hp,int res,int startRes,int ap) {
        this.name=name;
        baseHealth=maxHealth=health=hp;
        maxResource=res;
        resource=startRes;
        baseAP=maxAP=this.ap=ap;
        for(Stat stat:Stat.values()) bonuses.put(stat,new int[2]);
    }
    /** gets class damage attribute */
    public abstract int getPower();
    /** gets power label */
    public abstract String getPowerName();
    /** gets resource label */
    public abstract String getResourceName();
    /** gets available abilities */
    public abstract Ability[] getAbilities();
    /** reads a gear stat
     * @param stat modifier kind
     * @param percent percentage mode
     * @return summed gear bonus
     */
    private int bonus(Stat stat,boolean percent) { return bonuses.get(stat)[percent?1:0]; }
    /** rebuilds gear bonuses from all worn items, preventing stat drift
     * @param gear equipped items
     */
    public void setEquipment(Collection<Equipment> gear) {
        for(int[] pair:bonuses.values()) { pair[0]=0; pair[1]=0; } //reset all gear effects
        for(Equipment item:gear) for(Modifier effect:item.getModifiers()) {
            int[] pair=bonuses.get(effect.stat()); //target stat
            pair[effect.percent()?1:0]+=effect.value();
        }
        int oldMaxHealth=maxHealth,oldMaxAP=maxAP; //prior caps
        maxHealth=Math.max(1,baseHealth+bonus(Stat.MAX_HEALTH,false)+Math.round(baseHealth*bonus(Stat.MAX_HEALTH,true)/100f));
        health=Math.max(1,Math.min(maxHealth,health+(maxHealth-oldMaxHealth))); //gain/remove hp with maximum
        maxAP=Math.max(1,baseAP+bonus(Stat.AP,false)); //ap stays flat only
        ap=Math.max(0,Math.min(maxAP,ap+(maxAP-oldMaxAP)));
    }
    /** calculates damage inflicted by skills
     * @param base raw damage
     * @return rounded boosted damage
     */
    public int outgoingDamage(int base) {
        if(base<=0) return 0;
        int value=base+bonus(Stat.DAMAGE_DEALT,false); //flat damage first
        return Math.max(1,Math.round(value*(100+bonus(Stat.DAMAGE_DEALT,true))/100f));
    }
    /** calculates generated block
     * @param base ability block
     * @return rounded block after gear
     */
    public int blockAmount(int base) {
        if(base<=0) return 0;
        int value=base+defense+bonus(Stat.BLOCK,false); //flat block first
        return Math.max(1,Math.round(value*(100+bonus(Stat.BLOCK,true))/100f));
    }
    /** calculates reduced incoming damage after shield
     * @param raw unblocked damage
     * @return damage after gear
     */
    public int incomingDamage(int raw) {
        if(raw<=0) return 0;
        int value=Math.max(0,raw-bonus(Stat.DAMAGE_TAKEN,false)); //flat mitigation
        int percent=Math.min(75,bonus(Stat.DAMAGE_TAKEN,true)); //75% total cap
        return Math.max(1,Math.round(value*(100-percent)/100f)); //attacks deal at least 1 if unblocked
    }
    /** applies gold-find bonuses
     * @param base base reward
     * @return rounded boosted gold
     */
    public int goldReward(int base) {
        return base<=0?0:Math.max(1,Math.round(base*(100+bonus(Stat.GOLD_GAIN,true))/100f));
    }
    /** takes direct damage after gear modifiers
     * @param dmg raw unblocked hit
     * @return hp actually lost
     */
    public int receiveDamage(int dmg) {
        int before=health; //prior hp
        health=Math.max(0,health-incomingDamage(dmg));
        return before-health;
    }
    /** backwards-compatible damage action
     * @param dmg incoming damage
     */
    public void takeDamage(int dmg) { receiveDamage(dmg); }
    /** restores health
     * @param amount healing value
     */
    public void heal(int amount) { if(amount>0) health=Math.min(maxHealth,health+amount); }
    /** calculates resource generation from an ability
     * @param amount resource before gear
     * @return rounded resource gained
     */
    public int resourceGainAmount(int amount) {
        if(amount<=0) return 0;
        int base=amount+resourceGain+bonus(Stat.RESOURCE_GAIN,false); //flat bonus
        return Math.max(1,Math.round(base*(100+bonus(Stat.RESOURCE_GAIN,true))/100f));
    }
    /** gains class resource with gear modifiers
     * @param amount resource before gear
     */
    public void gainResource(int amount) {
        if(amount>0) resource=Math.min(maxResource,resource+resourceGainAmount(amount));
    }
    /** adds resource already calculated with equipment bonuses
     * @param amount final gain without another modifier application
     */
    public void gainCalculatedResource(int amount) {
        if(amount>0) resource=Math.min(maxResource,resource+amount);
    }
    /** spends resource if affordable
     * @param cost required resource
     * @return true if paid
     */
    public boolean spendResource(int cost) {
        if(cost<0||cost>resource) return false;
        resource-=cost;
        return true;
    }
    /** spends ap if affordable
     * @param cost required ap
     * @return true if paid
     */
    public boolean spendAP(int cost) {
        if(cost<0||cost>ap) return false;
        ap-=cost;
        return true;
    }
    /** refreshes ap for next turn */
    public void resetAP() { ap=maxAP; }
    /** checks character survival */
    public boolean isAlive() { return health>0; }
    /** basic getters */
    public String getName() { return name; }
    /** gets current hp */
    public int getHealth() { return health; }
    /** gets maximum hp */
    public int getMaxHealth() { return maxHealth; }
    /** gets combined flat block for compatibility */
    public int getDefense() { return defense+bonus(Stat.BLOCK,false); }
    /** gets current resource */
    public int getResource() { return resource; }
    /** gets resource cap */
    public int getMaxResource() { return maxResource; }
    /** gets remaining ap */
    public int getAP() { return ap; }
    /** gets maximum ap */
    public int getMaxAP() { return maxAP; }
    /** adjusts permanent defense for old console/API uses
     * @param amount stat change
     */
    public void addDefense(int amount) { defense=Math.max(0,defense+amount); }
    /** adjusts permanent resource gain
     * @param amount stat change
     */
    public void addResourceGain(int amount) { resourceGain=Math.max(0,resourceGain+amount); }
    /** adjusts permanently increased health
     * @param amount additional base hp
     */
    public void addMaxHealth(int amount) {
        if(amount<=0) return;
        baseHealth+=amount;
        maxHealth+=amount;
        health+=amount;
    }
    /** adds permanent ap
     * @param amount additional base ap
     */
    public void addAP(int amount) {
        if(amount<=0) return;
        baseAP+=amount;
        maxAP+=amount;
        ap+=amount;
    }
    /** instantly defeats player for testing */
    public void debugDefeat() { health=0; }
    /** formats status */
    @Override public String toString() {
        return name+" | HP: "+health+"/"+maxHealth+" | "+getResourceName()+": "+resource+"/"+maxResource
            +" | AP: "+ap+"/"+maxAP+" | "+getPowerName()+": "+getPower()+" | Block bonus: "+getDefense();
    }
}



