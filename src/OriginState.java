package local.origin.enhance;
import java.io.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.regex.*;
import android.os.Build;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

final class OriginState {
 private static final Pattern ROW=Pattern.compile("pkgname=([a-zA-Z0-9_.]+),\\s*pkguid=([0-9]+),\\s*currentstate=([01])");
 static boolean known(){return Device.KNOWN.equals(Build.MODEL);}
 /** Other vivo and iQOO phones may try the features, but nothing was checked there. */
 static boolean supported(){
  return "vivo".equalsIgnoreCase(Build.MANUFACTURER)&&(Build.VERSION.SDK_INT==36||Build.VERSION.SDK_INT==37);
 }
 /** Changing settings walks through the stock screens, so only builds that were checked are allowed. */
 static boolean tested(){
  return known()&&supported()&&("PD2405_A_16.1.25.1.W10".equals(Build.DISPLAY)||"PD2405_A_17.2.15.7.W10".equals(Build.DISPLAY));
 }
 static String read(Context c,String table){
  if(!supported())return "";
  String out=readResolver(c,table);
  if(!out.isEmpty())return out;
  return readShell(table);
 }
 private static String readResolver(Context c,String table){
  StringBuilder out=new StringBuilder();
  Uri uri=Uri.parse("content://com.vivo.permissionmanager.provider.permission/"+table);
  try(Cursor rows=c.getContentResolver().query(uri,null,null,null,null)){
   if(rows==null)return "";
   int pkg=rows.getColumnIndexOrThrow("pkgname"),uid=rows.getColumnIndexOrThrow("pkguid"),state=rows.getColumnIndexOrThrow("currentstate");
   while(rows.moveToNext()){
    String id=rows.getString(pkg),value=rows.getString(state);
    if(id==null||!id.matches("[a-zA-Z0-9_.]+")||rows.isNull(uid)||!("0".equals(value)||"1".equals(value)))continue;
    out.append(id).append('/').append(rows.getInt(uid)).append('/').append(value).append('\n');
    if(out.length()>100000)return "";
   }
   return out.toString();
  }catch(RuntimeException ignored){return "";}
 }
 private static String readShell(String table){
  if(!"bg_start_up_apps".equals(table)&&!"start_bg_activity".equals(table))return "";
  StringBuilder out=new StringBuilder();
  java.lang.Process p=null;
  try{
   p=new ProcessBuilder("/system/bin/content","query","--uri",
    "content://com.vivo.permissionmanager.provider.permission/"+table,
    "--projection","pkgname:pkguid:currentstate").start();
   try(BufferedReader br=new BufferedReader(new InputStreamReader(p.getInputStream()))){
    String line;
    while((line=br.readLine())!=null){
     Matcher m=ROW.matcher(line);
     if(!m.find())continue;
     out.append(m.group(1)).append('/').append(m.group(2)).append('/').append(m.group(3)).append('\n');
     if(out.length()>100000)return "";
    }
   }
   if(!p.waitFor(5,TimeUnit.SECONDS)){p.destroy();return "";}
   return out.toString();
  }catch(Exception ignored){return "";}
  finally{if(p!=null)p.destroy();}
 }
 static Map<String,String> decode(String raw){
  Map<String,String> result=new HashMap<>();
  for(String row:raw.split("\n")){
   int at=row.lastIndexOf('/');
   if(at<1)continue;
   String key=row.substring(0,at);
   result.put(key,result.containsKey(key)?"取得不可":PermissionValue.describe(row.substring(at+1)));
  }
  return result;
 }
}
