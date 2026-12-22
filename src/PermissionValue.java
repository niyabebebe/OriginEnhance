package local.origin.enhance;
final class PermissionValue {
 static String describe(String raw){
  return "0".equals(raw)?"許可":"1".equals(raw)?"未許可":"取得不可";
 }
 static String summary(String[] a){
  if(a.length==4&&"許可".equals(a[0])&&"許可".equals(a[1])&&"許可".equals(a[2])&&"制限なし相当".equals(a[3]))return "最適化済み";
  for(String v:a)if("未許可".equals(v)||(v!=null&&v.startsWith("制限あり")))return "未設定あり";
  return "判定不可";
 }
}
