package local.origin.enhance;
import java.text.Normalizer;
import java.util.regex.*;

/** Finds a one-time code in notification text. Needs a phrase that says so; a bare number is never enough. */
final class CodeFinder {
 private static final Pattern KEY=Pattern.compile(
  "(?:確認|認証|検証|セキュリティ|ログイン|サインイン|ワンタイム|アクセス)用?(?:コード|番号|キー|パスワード)|ワンタイムパス|パスコード|(?<!クーポン|キャンペーン|紹介|招待|商品|郵便|QR|バー)コード(?=は|:|が)"
  +"|验证码|驗證碼|校验码|动态码|인증번호"
  +"|\\b(?:verification|security|confirmation|log-?in|sign-?in|access|authentication|auth|one[- ]time|2fa|two-factor)[ -]?(?:code|pin|password|passcode)\\b"
  +"|\\botp\\b|\\bpasscode\\b|\\byour\\b.{0,30}?\\bcode\\b|(?<!coupon |promo |discount |referral )\\bcode(?= is\\b|:)",Pattern.CASE_INSENSITIVE);
 private static final Pattern CODE=Pattern.compile(
  "(?<![0-9A-Za-z¥$#+/=_@])(?<![0-9][-:.,])(?:[A-Z]{1,3}-)?([0-9]{3}[ -][0-9]{3}|[0-9]{4,8}|(?=[A-Z]*[0-9])(?=[0-9]*[A-Z])[A-Z0-9]{5,8})"
  +"(?![0-9A-Za-z]|[-/:.][0-9]|,[0-9]{3}(?![0-9])|[ -][0-9]{3}|\\s?(?:円|元|年|月|日|時|分|秒|%|ドル|ポイント|USD|JPY))");
 private static final Pattern OTHER=Pattern.compile("(?:注文|問い?合わ?せ|会員|口座|電話|予約|伝票|追跡|order|account|ending in|末尾|下\\s?4\\s?桁)[^0-9]{0,8}$",Pattern.CASE_INSENSITIVE);

 static String find(CharSequence... parts){
  StringBuilder b=new StringBuilder();
  for(CharSequence p:parts)if(p!=null&&b.indexOf(p.toString())<0)b.append(p).append('\n');
  if(b.length()==0||b.length()>4000)return null;
  String s=Normalizer.normalize(b,Normalizer.Form.NFKC);
  String best=null;int score=Integer.MAX_VALUE;
  Matcher c=CODE.matcher(s);
  while(c.find()){
   if(OTHER.matcher(s.substring(Math.max(0,c.start()-20),c.start())).find())continue;
   Matcher k=KEY.matcher(s);
   while(k.find()){
    int gap=c.start()>=k.end()?c.start()-k.end():k.start()>=c.end()?k.start()-c.end()+5:-1;
    if(gap>=0&&gap<=80&&gap<score){score=gap;best=c.group(1).replaceAll("[ -]","");}
   }
  }
  return best;
 }
}