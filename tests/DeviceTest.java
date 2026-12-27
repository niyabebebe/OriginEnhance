package local.origin.enhance;
import java.util.*;
public class DeviceTest {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static List<Device> p(String s){return Device.parse(Arrays.asList(s.split("\n")));}
 static String touch(int e,String n,int x,int y){return "add device 9: /dev/input/event"+e+"\n  name:     \""+n+"\"\n    ABS (0003): ABS_MT_SLOT           : value 0, min 0, max 9, fuzz 0\n                ABS_MT_POSITION_X     : value 0, min 0, max "+x+", fuzz 0\n                ABS_MT_POSITION_Y     : value 0, min 0, max "+y+", fuzz 0\n    INPUT_PROP_DIRECT\n";}
 static String keys(int e,String n,String k){return "add device 1: /dev/input/event"+e+"\n  name:     \""+n+"\"\n    KEY (0001): "+k+"\n";}
 public static void main(String[] a){
  String finger="add device 1: /dev/input/event6\n  name:     \"vivo_fp\"\n                ABS_MT_POSITION_X     : value 0, min 0, max 1000, fuzz 0\n                ABS_MT_POSITION_Y     : value 0, min 0, max 1000, fuzz 0\n";
  String x200=finger+touch(5,"vivo_ts",12599,27999)+keys(3,"goodixfp","KEY_HOME              KEY_POWER             KEY_MENU              KEY_BACK")
   +keys(2,"mt6991-mt6681 Headset Jack","KEY_VOLUMEDOWN        KEY_VOLUMEUP          KEY_PLAYPAUSE         02f8")+keys(0,"gpio-keys","KEY_VOLUMEUP")+keys(1,"mtk-pmic-keys","KEY_VOLUMEDOWN        KEY_POWER");
  Device t=Device.touch(p(x200));
  check(t!=null&&t.path.equals("/dev/input/event5")&&t.maxX==12599&&t.maxY==27999);
  List<Device> b=Device.buttons(p(x200));
  check(b!=null&&b.size()==2&&b.get(0).name.equals("mtk-pmic-keys")&&b.get(1).name.equals("gpio-keys"));
  // Unchanged on the X200 Pro, proportional elsewhere.
  for(int v=0;v<28000;v+=7)check(Device.scale(v,27999,28000)==v);
  check(Device.scale(1079,1079,12600)==12588&&Device.scale(2399,2399,28000)==27988&&Device.scale(2345,2399,28000)<27370&&Device.scale(2346,2399,28000)>=27370);
  check(Device.covers(12599,27999,1260,2800)&&Device.covers(12599,27999,1080,2400)&&Device.covers(1439,3199,1440,3200));
  check(!Device.covers(12599,27999,2800,1260)&&!Device.covers(12599,27999,2000,2200)&&!Device.covers(12599,27999,0,0));
  // Another layout: three separate devices.
  String other=touch(4,"ts",1079,2399)+keys(0,"pwrkey","KEY_POWER")+keys(1,"resin","KEY_VOLUMEDOWN")+keys(2,"gpio-keys","KEY_VOLUMEUP");
  check(Device.touch(p(other)).maxX==1079&&Device.buttons(p(other)).size()==3);
  // Unsure: two panels, two power keys, a missing key, a bad path.
  check(Device.touch(p(x200+touch(8,"ts2",2199,2479)))==null);
  check(Device.buttons(p(x200+keys(9,"other","KEY_POWER")))==null);
  check(Device.buttons(p(keys(0,"pwrkey","KEY_POWER")))==null&&Device.touch(p(finger))==null&&Device.touch(p(""))==null);
  check(p("add device 1: /dev/input/mouse0\n  name: \"m\"\n    KEY (0001): KEY_POWER\n").isEmpty());
  System.out.println("PASS");
 }
}