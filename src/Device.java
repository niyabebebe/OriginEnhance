package local.origin.enhance;

import java.util.*;
import java.util.regex.*;

/** Finds the touchscreen and the side buttons in the output of "getevent -pl". Refuses to guess when unsure. */
final class Device {
 /** The only model everything was checked on. */
 static final String KNOWN="V2405A";
 private static final Pattern MAX=Pattern.compile("min 0, max ([0-9]+),");
 final String path;
 String name="";
 int maxX,maxY;
 boolean slots,direct;
 final Set<String> keys=new HashSet<>();
 private Device(String path){this.path=path;}

 static List<Device> parse(Iterable<String> lines){
  List<Device> all=new ArrayList<>();
  Device d=null;
  for(String s:lines){
   if(s.startsWith("add device")){
    d=new Device(s.substring(s.lastIndexOf(' ')+1).trim());
    if(d.path.matches("/dev/input/event[0-9]+"))all.add(d);
    continue;
   }
   if(d==null)continue;
   int q=s.indexOf('"');
   if(s.contains("name:")&&q>=0&&s.lastIndexOf('"')>q){d.name=s.substring(q+1,s.lastIndexOf('"'));continue;}
   if(s.contains("ABS_MT_SLOT"))d.slots=true;
   if(s.contains("INPUT_PROP_DIRECT"))d.direct=true;
   Matcher m=MAX.matcher(s);
   if(s.contains("ABS_MT_POSITION_X")&&m.find())d.maxX=number(m.group(1));
   else if(s.contains("ABS_MT_POSITION_Y")&&m.find())d.maxY=number(m.group(1));
   for(String w:s.trim().split("\\s+"))if(w.startsWith("KEY_"))d.keys.add(w);
  }
  return all;
 }
 private static int number(String s){try{return Integer.parseInt(s);}catch(NumberFormatException e){return 0;}}

 /** The one direct multi-touch panel, or null when there is none or more than one. */
 static Device touch(List<Device> all){
  Device found=null;
  for(Device d:all){
   if(!d.slots||!d.direct||d.maxX<=0||d.maxY<=0)continue;
   if(found!=null)return null;
   found=d;
  }
  return found;
 }
 /** The panel has to cover the whole portrait screen, or the bottom strip would be somewhere else. */
 static boolean covers(int maxX,int maxY,int width,int height){
  if(width<=0||height<=width)return false;
  double panel=(maxX+1)/(double)(maxY+1),screen=width/(double)height;
  return Math.abs(panel-screen)<=screen*0.03;
 }
 /** Raw values in the units the gesture limits were measured in, 12600 by 28000. */
 static int scale(int raw,int max,int units){return max+1==units?raw:(int)((long)raw*units/(max+1));}

 /** Devices holding Power and both volume keys, each on exactly one device; null when unsure. */
 static List<Device> buttons(List<Device> all){
  List<Device> found=new ArrayList<>();
  for(String key:new String[]{"KEY_POWER","KEY_VOLUMEDOWN","KEY_VOLUMEUP"}){
   Device one=null;
   for(Device d:all){
    // Fingerprint sensors, headsets and keyboards also report some of these keys.
    if(!d.keys.contains(key)||d.keys.contains("KEY_HOME")||d.keys.contains("KEY_BACK")||d.keys.contains("KEY_PLAYPAUSE")||d.keys.contains("KEY_ENTER"))continue;
    if(one!=null)return null;
    one=d;
   }
   if(one==null)return null;
   if(!found.contains(one))found.add(one);
  }
  return found;
 }
}