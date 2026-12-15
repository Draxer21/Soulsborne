import com.draxer.soulsborne.core.*;
public class CombatSessionTest {
    static void check(boolean ok) { if(!ok) throw new AssertionError(); }
    public static void main(String[] args) {
        var p=new PlayerState(); var s=new CombatSession();
        check(!s.roll(p,50)); check(s.roll(p,0)); check(p.stamina()==85);
        check(!s.invulnerable()); check(!s.attack(p,10)); check(!s.roll(p,0));
        s.tick(); check(s.invulnerable());
        for(int i=0;i<7;i++) s.tick(); check(!s.invulnerable());
        for(int i=0;i<4;i++) s.tick(); check(!s.rolling());
        check(s.attack(p,10)); check(!s.attack(p,10)); check(!s.roll(p,0));
        for(int i=0;i<6;i++) s.tick(); check(s.block(p,15));
        for(int i=0;i<5;i++) check(s.sprint(p,true,false)); check(p.stamina()==57);
        check(!s.sprint(p,true,true)); p.spendStamina(57); check(!s.attack(p,10));
        for(int i=0;i<20;i++) p.tick(); check(p.stamina()==0); p.tick(); check(p.stamina()==2);
        System.out.println("CombatSessionTest OK");
    }
}
