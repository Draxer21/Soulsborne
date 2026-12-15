import com.draxer.soulsborne.core.*;
public class SoulCycleTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
 var s=new PlayerState();var c=new SoulCycle();var a=new SoulCycle.Site("overworld",10,64,10);var b=new SoulCycle.Site("nether",10,64,10);
 s.award(500);c.death(s,a);check(s.souls()==0);check(c.recover(s,b)==0);check(c.recover(s,a)==500);check(c.recover(s,a)==0);
 c.death(s,a);c.death(s,b);check(c.remnant()==null);s.award(100);c.death(s,b);check(c.recover(s,a)==0);
 check(!c.drink(false));for(int i=0;i<3;i++)check(c.drink(true));check(!c.drink(true));
 c.rest(s,a);check(c.charges()==3 && c.checkpoint().equals(a));check(c.remnant().souls()==100);
 var restored=SoulCycle.restore(c.remnant(),c.checkpoint(),-5);check(restored.charges()==0);check(restored.recover(s,b)==100);
 System.out.println("SoulCycleTest OK");
 }
}
