import adventure.characters.*;
import adventure.combat.*;
import adventure.enchants.*;
import adventure.enchants.Enchantment.Type;
import adventure.game.AdventureGame;
import adventure.items.*;
import adventure.items.Equipment.Slot;
import adventure.items.Equipment.Modifier;
import adventure.items.Equipment.Stat;
import adventure.items.Equipment.Rarity;
import adventure.util.GameLogger;
import adventure.world.*;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** runs independent backend unit tests with no external testing library */
public final class GameTests {
    /** total case counts */
    private static int passed,failed; //test summary
    /** runs a named test and reports the result */
    private static void test(String name,Runnable body) {
        try {
            body.run();
            passed++;
            System.out.println("PASS | "+name);
        } catch(Throwable error) {
            failed++;
            System.out.println("FAIL | "+name+" | "+error);
            error.printStackTrace(System.out);
        }
    }
    /** checks a required assertion */
    private static void check(boolean condition,String message) {
        if(!condition) throw new AssertionError(message);
    }
    /** checks an exact integer result */
    private static void equal(int actual,int expected,String message) {
        if(actual!=expected) throw new AssertionError(message+" expected="+expected+" actual="+actual);
    }
    /** checks rejected invalid construction */
    private static void rejects(Runnable action) {
        try { action.run(); }
        catch(IllegalArgumentException expected) { return; }
        throw new AssertionError("Expected IllegalArgumentException");
    }
    /** creates a test item without external sprite files */
    private static Equipment item(Slot slot,Rarity rarity,Modifier... mods) {
        return new Equipment("Test "+slot,slot,rarity,List.of(mods),"item201.png",12);
    }
    /** enters the shop using existing map choices */
    private static AdventureGame openShop() {
        AdventureGame game=new AdventureGame(new Warrior());
        game.chooseNode(2); //treasure on row 0
        game.chooseNode(2); //rest on row 1
        game.chooseNode(2); //shop on row 2
        check(game.isShopping(),"shop should be open");
        return game;
    }
    /** creates deterministic buying power for a shop test */
    private static void setGoldForTest(AdventureGame game,int value) {
        try {
            Field field=AdventureGame.class.getDeclaredField("gold"); //test fixture only
            field.setAccessible(true);
            field.setInt(game,value);
        } catch(ReflectiveOperationException error) { throw new AssertionError(error); }
    }
    /** runs all tests and sets nonzero exit status on failure */
    public static void main(String[] args) throws Exception {
        System.out.println("MY ADVENTURE GAME | AUTOMATED UNIT TESTS");
        test("invalid enemy health rejected",()->rejects(()->new Enemy("Bad",0,3)));
        test("invalid stage number rejected",()->rejects(()->new Stage(4)));
        test("stage boss marked for aggressive AI",()->check(new Stage(2).createEnemy(NodeType.BOSS).isBoss(),"boss flag"));
        test("regular enemy uses fixed attack on first turn",()->check(new Enemy("Test",20,6).willAttack(),"first attack"));
        test("fixed pattern defends every third turn",()->{
            Enemy foe=new Enemy("Test",30,3);
            foe.nextTurn();foe.nextTurn();
            check(!foe.willAttack(),"third turn should defend");
        });
        test("AI attacks an unprotected hero",()->{
            EnemyAI.Decision d=EnemyAI.choose(new Enemy("Test",80,9),new Warrior(),0);
            check(d.attack(),"expected attack");
        });
        test("AI defends against large persistent block",()->{
            EnemyAI.Decision d=EnemyAI.choose(new Enemy("Test",80,9),new Warrior(),40);
            check(!d.attack(),"expected defend against shield");
        });
        test("AI exploits a lethal attack opportunity",()->{
            Wizard hero=new Wizard(); hero.takeDamage(65);
            EnemyAI.Decision d=EnemyAI.choose(new Enemy("Test",80,9),hero,0);
            check(d.attack(),"should finish wounded hero");
        });
        test("boss aggression raises attack score",()->{
            EnemyAI.Decision normal=EnemyAI.choose(new Enemy("Test",80,9),new Warrior(),0);
            EnemyAI.Decision boss=EnemyAI.choose(new Enemy("Test",80,9,true),new Warrior(),0); //boss flag
            equal(boss.attackScore()-normal.attackScore(),12,"boss aggression bonus");
        });
        test("AI rejects missing player",()->rejects(()->EnemyAI.choose(new Enemy("Test",30,6),null,0)));
        test("AI decision remains locked after player builds block",()->{
            Combat fight=new Combat(new Warrior(),new Enemy("Test",80,9),new CardEnchantments(),0,true);
            boolean planned=fight.enemyWillAttack();
            fight.playAbility(1); //defend
            check(fight.enemyWillAttack()==planned,"intent changed midturn");
        });
        test("AI defender action matches locked intent",()->{
            Combat fight=new Combat(new Warrior(),new Enemy("Test",80,9),new CardEnchantments(),0,true);
            fight.playAbility(1);fight.playAbility(1); //18 block, AI attack still locked
            fight.endTurn(); //no hp loss, AI sees retained shield and may defend
            boolean planned=fight.enemyWillAttack();
            String preview=fight.getEnemyIntent();
            String result=fight.endTurn();
            check(planned==result.contains(" attacks for "),"intent did not match action: "+preview+" / "+result);
        });
        test("block persists after partial absorption",()->{
            Warrior hero=new Warrior();Combat fight=new Combat(hero,new Enemy("Test",100,6));
            fight.playAbility(1); //9 block
            fight.endTurn(); //6 absorbed
            equal(fight.getBlock(),3,"remaining block");
            equal(hero.getHealth(),100,"fully blocked hit should deal no hp damage");
        });
        test("block persists across a defend turn",()->{
            Combat fight=new Combat(new Warrior(),new Enemy("Test",100,6));
            fight.endTurn();fight.endTurn(); //two attacks
            fight.playAbility(1); //9 block
            fight.endTurn(); //third enemy turn defends, does not attack
            equal(fight.getBlock(),9,"block after defend turn");
        });
        test("enemy block persists until consumed",()->{
            Enemy enemy=new Enemy("Test",40,6);enemy.addBlock(8);
            equal(enemy.takeDamage(5),0,"blocked hit");
            equal(enemy.getBlock(),3,"partial block remaining");
            equal(enemy.takeDamage(4),1,"overflow damage");
            equal(enemy.getBlock(),0,"block exhausted");
        });
        test("damage intent shows block only when relevant",()->{
            Combat fight=new Combat(new Warrior(),new Enemy("Test",40,8));
            equal(fight.getEnemyIntent().indexOf('('),-1,"unexpected modifiers");
            fight.playAbility(1);
            check(fight.getEnemyIntent().contains("-8 block"),"missing shield modifier");
        });
        test("armor preview matches rounded actual damage",()->{
            Warrior hero=new Warrior();
            hero.setEquipment(List.of(item(Slot.ARMOR,Rarity.COMMON,new Modifier(Stat.DAMAGE_TAKEN,10,true))));
            Combat fight=new Combat(hero,new Enemy("Test",100,13));
            check(fight.getEnemyIntent().contains("-1 armor"),"armor preview");
            fight.endTurn();
            equal(hero.getHealth(),88,"13 reduced to 12");
        });
        test("block and armor reductions display together",()->{
            Warrior hero=new Warrior();
            hero.setEquipment(List.of(item(Slot.ARMOR,Rarity.COMMON,new Modifier(Stat.DAMAGE_TAKEN,10,true))));
            Combat fight=new Combat(hero,new Enemy("Test",100,20));
            fight.playAbility(1); //9 block
            check(fight.getEnemyIntent().contains("-9 block")&&fight.getEnemyIntent().contains("-1 armor"),"dual reduction preview");
        });
        test("cannot play unaffordable resource card",()->{
            Combat fight=new Combat(new Warrior(),new Enemy("Test",150,3));
            check(fight.playAbility(3).contains("Not enough"),"expected rejection");
            check(!fight.wasLastAbilityPlayed(),"must not mark rejected card successful");
        });
        test("invalid ability index is rejected",()->{
            Combat fight=new Combat(new Warrior(),new Enemy("Test",60,3));
            check(fight.playAbility(-1).contains("Invalid"),"negative slot should fail");
        });
        test("zero AP card cannot be reused in one turn",()->{
            CardEnchantments cards=new CardEnchantments();
            Warrior hero=new Warrior();
            check(cards.bind(0,hero.getAbilities()[0],new Enchantment(Type.FREE_ONCE,Enchantment.Rarity.LEGENDARY,1)),"bind free card");
            Combat fight=new Combat(hero,new Enemy("Test",500,1),cards,0);
            check(fight.playAbility(0).contains("uses"),"first use should work");
            check(fight.wasLastAbilityPlayed(),"zero AP should report success");
            check(fight.playAbility(0).contains("already used"),"second use should fail");
            fight.endTurn();
            check(fight.playAbility(0).contains("uses"),"usable next turn");
        });
        test("echo repeats without charging AP twice",()->{
            CardEnchantments cards=new CardEnchantments();Warrior hero=new Warrior();
            cards.bind(0,hero.getAbilities()[0],new Enchantment(Type.REPEAT,Enchantment.Rarity.LEGENDARY,1));
            Combat fight=new Combat(hero,new Enemy("Test",500,1),cards,0);
            fight.playAbility(0);
            equal(hero.getAP(),2,"one AP spent");
            equal(fight.getEnemy().getHealth(),500-34,"two 17-damage hits");
        });
        test("enchantment limit is two per card",()->{
            CardEnchantments cards=new CardEnchantments();Ability skill=new Warrior().getAbilities()[0];
            Enchantment a=new Enchantment(Type.RESOURCE,Enchantment.Rarity.COMMON,3);
            check(cards.bind(0,skill,a),"first enchant");
            check(cards.bind(0,skill,a),"second enchant");
            check(!cards.bind(0,skill,a),"third must fail");
        });
        test("Echo cannot appear as Rare",()->rejects(()->new Enchantment(Type.REPEAT,Enchantment.Rarity.RARE,1)));
        test("Efficient is Epic only",()->{
            check(Enchantment.availableAt(Type.AP_REDUCE,Enchantment.Rarity.EPIC),"epic allowed");
            check(!Enchantment.availableAt(Type.AP_REDUCE,Enchantment.Rarity.LEGENDARY),"legendary forbidden");
        });
        test("shop stock remains stable before purchases",()->{
            AdventureGame game=openShop();
            Equipment[] before=game.getShopItems(),after=game.getShopItems();
            equal(before.length,4,"four items");
            for(int i=0;i<4;i++) check(before[i]==after[i],"stock rerolled");
        });
        test("insufficient gold cannot buy an item",()->{
            AdventureGame game=openShop();setGoldForTest(game,0);
            int size=game.getShopItems().length;
            check(game.buyGear(0).contains("Not enough"),"insufficient gold expected");
            equal(game.getShopItems().length,size,"stock must remain");
        });
        test("purchase deducts gold and removes one item",()->{
            AdventureGame game=openShop();setGoldForTest(game,300);
            Equipment bought=game.getShopItems()[0];
            check(game.buyGear(0).startsWith("Purchased"),"purchase success");
            equal(game.getGold(),300-bought.getPrice(),"price deducted");
            equal(game.getShopItems().length,3,"item removed");
            check(game.getInventory().getItems().contains(bought),"item added to bag");
        });
        test("equip and unequip restore maximum AP",()->{
            Warrior hero=new Warrior();Inventory bag=new Inventory();
            Equipment apRing=item(Slot.RING,Rarity.EPIC,new Modifier(Stat.AP,1,false));
            bag.add(apRing);
            check(bag.equip(0,hero).startsWith("Equipped"),"equip");
            equal(hero.getMaxAP(),4,"ring AP bonus");
            bag.unequip(3,hero);
            equal(hero.getMaxAP(),3,"AP cap restored");
        });
        test("max HP equipment is reversible",()->{
            Warrior hero=new Warrior();Inventory bag=new Inventory();
            bag.add(item(Slot.HELMET,Rarity.COMMON,new Modifier(Stat.MAX_HEALTH,10,true)));
            bag.equip(0,hero);
            equal(hero.getMaxHealth(),110,"increased max HP");
            bag.unequip(0,hero);
            equal(hero.getMaxHealth(),100,"restored max HP");
        });
        test("all three stages and bosses remain playable",()->{
            AdventureGame game=new AdventureGame(new Warrior(),true);
            for(int stage=1;stage<=3;stage++) {
                for(int row=0;row<3;row++) {
                    if(row==0) game.chooseNode(2); //treasure
                    else if(row==1) game.chooseNode(2); //rest
                    else { game.chooseNode(2);game.leaveShop(); } //shop
                }
                game.chooseNode(1); //boss
                check(game.getCombat()!=null,"boss combat");
                game.getCombat().debugFinish(true);
                game.resolveBattle();
                game.skipEnchant();
                if(stage<3) equal(game.getStage().getNumber(),stage+1,"next stage");
            }
            check(game.hasWon(),"run must finish successfully");
        });
        test("logging produces real game and ai events",()->{
            GameLogger.info("TEST final successful log assertion");
            try {
                String log=Files.readString(Path.of("logs/game.log"));
                check(log.contains("RUN start")&&log.contains("AI enemy=")&&log.contains("COMBAT"),"missing meaningful events");
            } catch(Exception error) { throw new AssertionError(error); }
        });
        test("recoverable errors are recorded with stack traces",()->{
            GameLogger.error("TEST simulated recoverable failure",new IllegalStateException("expected test exception"));
            try {
                String log=Files.readString(Path.of("logs/game.log"));
                check(log.contains("TEST simulated recoverable failure")&&log.contains("expected test exception"),"missing exception details");
            } catch(Exception error) { throw new AssertionError(error); }
        });
        System.out.println("RESULT: "+passed+" passed, "+failed+" failed");
        if(failed>0) System.exit(1);
    }
}
