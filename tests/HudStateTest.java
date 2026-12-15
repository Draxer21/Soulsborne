import com.draxer.soulsborne.core.HudState;
public class HudStateTest {
 public static void main(String[] args){
  assert HudState.pixels(50,100,132)==66;
  assert HudState.pixels(120,100,132)==132;
  assert HudState.pixels(-10,100,132)==0;
  assert HudState.pixels(1,0,132)==0;
  assert HudState.pixels(Double.NaN,100,132)==0;
  assert HudState.direction(false,false,true,false).equals("left");
  assert HudState.direction(false,false,false,false).equals("back");
  assert HudState.direction(true,false,true,false).equals("forward");
  System.out.println("HudStateTest OK");
 }
}
