import com.draxer.soulsborne.core.*;
public class CoreTest {
 public static void main(String[] args) {
  var p=new PlayerState(); assert p.level()==1; assert p.maxStamina()==100; assert p.spendStamina(100); assert !p.spendStamina(1); for(int i=0;i<70;i++)p.tick(); assert p.stamina()==100;
  p.award(1000); assert p.upgrade(Stat.VIGOR); assert p.level()==2; assert p.maxHealth()==20.5; assert p.dropSouls()==885; assert p.souls()==0;
  assert Combat.load(15,50)==Combat.Load.MEDIUM; assert Combat.dodge(Combat.Load.OVERLOADED)==null; assert Combat.dodge(Combat.Load.LIGHT).invulnerable(1); assert !Combat.dodge(Combat.Load.LIGHT).invulnerable(8);
  var posture=new Combat.Posture(100); assert !posture.hit(60); assert posture.hit(40); assert posture.fraction()==0;
  System.out.println("CoreTest OK");
 }
}
