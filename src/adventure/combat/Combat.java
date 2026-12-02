package adventure.combat;
import adventure.characters.*;
import adventure.enchants.CardEnchantments;
import adventure.enchants.CardEnchantments.Values;
import java.util.Arrays;
import adventure.util.GameLogger;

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
    private int block; //persistent shield, consumed by enemy hits
    /** enemy intent is chosen once per player turn */
    private final boolean intelligentEnemy; //user option
    private boolean plannedAttack; //locked attack/defend action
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
        this(player,enemy,enchants,goldSaved,false);
    }
    /** starts a fight with the selected enemy ai option
     * @param player active hero
     * @param enemy active foe
     * @param enchants permanent card effects
     * @param goldSaved gold held at battle start
     * @param intelligentEnemy enables utility-based decisions
     */
    public Combat(GameCharacter player,Enemy enemy,CardEnchantments enchants,int goldSaved,boolean intelligentEnemy) {
        if(player==null||enemy==null||enchants==null) throw new IllegalArgumentException("Missing combat data");
        this.player=player;
        this.enemy=enemy;
        this.enchants=enchants;
        this.goldSaved=Math.max(0,goldSaved);
        this.intelligentEnemy=intelligentEnemy;
        player.resetAP();
        GameLogger.info("COMBAT start hero="+player.getName()+" enemy="+enemy.getName()+" ai="+intelligentEnemy);
        planEnemyIntent(); //visible intent stays locked for this turn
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
    /** returns the action actually planned for the next enemy turn */
    public boolean enemyWillAttack() { return plannedAttack; }
    /** reports whether the optional ai is enabled for this fight */
    public boolean isIntelligentEnemy() { return intelligentEnemy; }
    /** chooses the next intent once, logging its utility scores when ai is enabled */
    private void planEnemyIntent() {
        if(!intelligentEnemy) {
            plannedAttack=enemy.willAttack(); //original attack/attack/defend cycle
            return;
        }
        try {
            EnemyAI.Decision choice=EnemyAI.choose(enemy,player,block); //utility scores
            plannedAttack=choice.attack();
            GameLogger.info("AI enemy="+enemy.getName()+" attackScore="+choice.attackScore()+" defendScore="+choice.defendScore()
                +" selected="+(plannedAttack?"ATTACK":"DEFEND")+" reason="+choice.reason()+" heroBlock="+block);
        } catch(RuntimeException error) {
            plannedAttack=enemy.willAttack(); //safe fallback to original enemy pattern
            GameLogger.error("AI failed; using fixed enemy intent for "+enemy.getName(),error);
        }
    }
    /** previews the next enemy hit after block and equipment
     * @return exact projected hit, or defense intent
     */
    public String getEnemyIntent() {
        if(!plannedAttack) return "Block +"+enemy.getBlockGain();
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
        if(invalid!=null) {
            GameLogger.warn("ABILITY rejected hero="+player.getName()+" slot="+index+" reason="+invalid);
            return invalid;
        }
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
        GameLogger.info("ABILITY "+result+" apRemaining="+player.getAP()+" heroBlock="+block+" enemyHP="+enemy.getHealth());
        return result;
    }
    /** resolves enemy action and refreshes the new turn
     * @return enemy action summary
     */
    public String endTurn() {
        if(isOver()) return "Battle already ended.";
        String result; //enemy action log
        if(plannedAttack) {
            int absorbed=Math.min(enemy.getDamage(),block); //shield consumed by attack
            block-=absorbed; //retain unused player block between turns
            int exposed=enemy.getDamage()-absorbed; //damage reaching equipment
            int taken=player.receiveDamage(exposed); //gear mitigation exactly once
            result=enemy.getName()+" attacks for "+taken+" HP ("+absorbed+" blocked).";
        } else {
            int gained=enemy.getBlockGain(); //scales alongside attack every two turns
            enemy.addBlock(gained); //persistent shield until consumed
            result=enemy.getName()+" gains "+gained+" block.";
        }
        GameLogger.info("ENEMY "+result+" heroHP="+player.getHealth()+" heroBlock="+block+" enemyBlock="+enemy.getBlock());
        if(player.isAlive()) {
            player.resetAP();
            Arrays.fill(used,false); //reset free-card lock each turn
            enemy.nextTurn();
            planEnemyIntent(); //evaluate after the enemy acts, before player chooses cards
        } else GameLogger.info("COMBAT defeat hero="+player.getName()+" enemy="+enemy.getName());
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
        GameLogger.info("DEBUG result="+(killEnemy?"enemy defeated":"hero defeated"));
        return killEnemy?"Test: enemy defeated.":"Test: player defeated.";
    }
}



