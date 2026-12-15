import com.draxer.soulsborne.core.*;
import java.util.Map;
public class PersistenceTest {
 public static void main(String[] args) {
  var p=new PlayerState(); p.award(1000); p.upgrade(Stat.ENDURANCE); p.spendStamina(30); p.spendFocus(20);
  var q=PlayerState.restore(p.snapshot()); assert q.snapshot().equals(p.snapshot());
  for(int i=0;i<21;i++){p.tick();q.tick();} assert q.snapshot().equals(p.snapshot());
  var broken=PlayerState.restore(new PlayerState.Snapshot(Map.of(Stat.VIGOR,999,Stat.MIND,-7),-1,-10,999,999));
  assert broken.stat(Stat.VIGOR)==99; assert broken.stat(Stat.MIND)==10; assert broken.souls()==0; assert broken.stamina()==0; assert broken.focus()==60; assert broken.snapshot().regenDelay()==20;
  p.award(Long.MAX_VALUE); p.award(1); assert p.souls()==Long.MAX_VALUE;
  q.rest(); assert q.stamina()==q.maxStamina() && q.focus()==q.maxFocus();
  System.out.println("PersistenceTest OK");
 }
}
