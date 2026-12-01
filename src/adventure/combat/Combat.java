package adventure.combat;
import adventure.characters.*;
import adventure.enchants.CardEnchantments;
import adventure.enchants.CardEnchantments.Values;
import java.util.Arrays;

/** applies player skills, card enchants, equipment, and enemy intents */
public class Combat {
    /** fighters and permanent card enchantments */
    private final GameCharacter player; //active hero
    private final Enemy enemy; //active foe
    private final CardEnchantments enchants; //run enchant state
    private final int goldSaved; //gold held at battle start
    /** current turn status */
    private final boolean[] used=new boolean[4]; //once-per-turn free cards
    private boolean lastPlayed; //reports success even if no ap spent
    private int block; //temporary shield
    /** creates combat without saved enchantments
     * @param player current hero
     * @param enemy active foe
     */
    public Combat(GameCharacter player,Enemy enemy) { this(player,enemy,new CardEnchantments(),0); }
    /** starts an enchanted battle
     * @param player current hero
     * @param enemy active foe
     * @param enchants permanent card enchantments
     * @param goldSaved current gold for golden strike
     */
    public Combat(GameCharacter player,Enemy enemy,CardEnchantments enchants,int goldSaved) {
        if(player==null||enemy==null||enchants==null) throw new IllegalArgumentException("Missing combat data");
        this.player=player;
        this.enemy=enemy;
        this.enchants=enchants;
        this.goldSaved=Math.max(0,goldSaved);
        player.resetAP();
    }
    /** gets current player */
    public GameCharacter getPlayer() { return player; }
    /** gets current enemy */
    public Enemy getEnemy() { return enemy; }
    /** gets current block */
    public int getBlock() { return block; }
    /** gets permanent card modifiers */
    public CardEnchantments getEnchants() { return enchants; }
    /** gets gold counted by golden strike */
    public int getGoldSaved() { return goldSaved; }
    /** checks battle end */
    public boolean isOver() { return !player.isAlive()||!enemy.isAlive(); }
    /** calculates current displayed card stats
     * @param index card number
     * @return modified card values
     */
    public Values cardValues(int index) {
        return enchants.values(index,player.getAbilities()[index],player,goldSaved);
    }
    /** checks a card's restrictions and costs
     * @param index card number
     * @return null when playable, otherwise reason
     */
    public String cannotPlay(int index) {
        if(isOver()) return "Battle already ended.";
        if(index<0||index>=player.getAbilities().length) return "Invalid ability number.";
        Values values=cardValues(index); //calculated costs
        if(values.once()&&used[index]) return "This free card was already used this turn.";
        if(player.getAP()<values.ap()) return "Not enough AP.";
        if(player.getResource()<values.resource()) return "Not enough "+player.getResourceName()+".";
        return null;
    }
    /** checks last play success, including zero-ap cards */
    public boolean wasLastAbilityPlayed() { return lastPlayed; }
    /** previews the next enemy hit after block and equipment
     * @return exact projected hit, or defense intent
     */
    public String getEnemyIntent() {
        if(!enemy.willAttack()) return "Block +8";
        int raw=enemy.getDamage(); //unmodified attack
        int absorbed=Math.min(raw,block); //current shield absorbs first
        int exposed=raw-absorbed; //damage reaching armor
        int after=player.incomingDamage(exposed); //same calculation as the real hit
        int reduction=Math.max(0,exposed-after); //flat and percent armor reduction
        String result=raw+" dmg"; //clean baseline intent
        if(absorbed>0||reduction>0) {
            String detail=absorbed>0?"-"+absorbed+" block":""; //shield reduction
            if(reduction>0) detail+=(detail.isEmpty()?"":", ")+"-"+reduction+" armor"; //gear reduction
            result+=" ("+detail+")";
        }
        return result;
    }
    /** executes a card once or repeatedly with single activation cost
     * @param index selected card
     * @return action summary or rejection
     */
    public String playAbility(int index) {
        lastPlayed=false;
        String invalid=cannotPlay(index); //cost and turn restrictions
        if(invalid!=null) return invalid;
        Ability skill=player.getAbilities()[index]; //base skill
        Values value=cardValues(index); //enchanted skill
        player.spendAP(value.ap()); //cost paid once, not per repeated cast
        player.spendResource(value.resource());
        used[index]=true;
        lastPlayed=true;
        int totalDamage=0,totalBlock=0,totalHeal=0,totalGain=0; //actual changes
        int performed=0; //casts executed
        for(int repeat=0;repeat<value.casts();repeat++) {
            if(!enemy.isAlive()) break;
            performed++;
            if(value.damage()>0) totalDamage+=enemy.takeDamage(value.damage());
            if(value.block()>0) { block+=value.block();totalBlock+=value.block(); }
            if(value.healing()>0) {
                int before=player.getHealth(); //health before healing
                player.heal(value.healing());
                totalHeal+=player.getHealth()-before;
            }
            if(value.gain()>0) {
                int before=player.getResource(); //resource before gain
                player.gainCalculatedResource(value.gain());
                totalGain+=player.getResource()-before;
            }
        }
        String result=player.getName()+" uses "+skill.name()+(performed>1?" x"+performed:"")+".";
        if(value.damage()>0) result+=" Deals "+totalDamage+" damage.";
        if(totalBlock>0) result+=" Gains "+totalBlock+" block.";
        if(totalHeal>0) result+=" Heals "+totalHeal+" HP.";
        if(totalGain>0) result+=" Gains "+totalGain+" "+player.getResourceName()+".";
        return result;
    }
    /** resolves enemy action and refreshes the new turn
     * @return enemy action summary
     */
    public String endTurn() {
        if(isOver()) return "Battle already ended.";
        String result; //enemy action log
        if(enemy.willAttack()) {
            int exposed=Math.max(0,enemy.getDamage()-block); //damage after shield
            int taken=player.receiveDamage(exposed); //gear mitigation exactly once
            result=enemy.getName()+" attacks for "+taken+" HP after block and equipment.";
        } else {
            enemy.addBlock(8);
            result=enemy.getName()+" gains 8 block.";
        }
        block=0;
        if(player.isAlive()) {
            player.resetAP();
            Arrays.fill(used,false); //reset free-card lock each turn
            enemy.nextTurn();
        }
        return result;
    }
    /** forces victory or defeat for testing
     * @param killEnemy true for victory
     * @return result message
     */
    public String debugFinish(boolean killEnemy) {
        if(isOver()) return "Battle already finished.";
        if(killEnemy) enemy.debugDefeat();
        else player.debugDefeat();
        return killEnemy?"Test: enemy defeated.":"Test: player defeated.";
    }
}


