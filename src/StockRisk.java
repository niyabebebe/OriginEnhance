package local.origin.enhance;
final class StockRisk {
 static final String[] LABEL={"削除推奨","削除は任意","要注意","削除非推奨","未確認"};
 static int level(String id){
  switch(id){
   case "android":case "com.android.systemui":case "com.android.settings":
   case "com.android.phone":case "com.android.providers.settings":
   case "com.android.providers.telephony":case "com.android.permissioncontroller":
   case "com.google.android.permissioncontroller":case "com.vivo.permissionmanager":
   case "com.iqoo.secure":case "com.bbk.launcher2":case "com.vivo.abe":
   case "com.iqoo.powersaving":case "com.vivo.appfilter":return 3;
   case "com.vivo.agent":case "com.android.camera":
   case "com.google.android.googlequicksearchbox":case "com.google.android.gms":return 2;
   default:return 4;
  }
 }
}
