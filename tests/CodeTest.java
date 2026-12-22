package local.origin.enhance;

public final class CodeTest {
 static void is(String want,String... text){
  String got=CodeFinder.find(text);
  if(want==null?got!=null:!want.equals(got))throw new AssertionError(want+" <> "+got+" : "+String.join(" | ",text));
 }
 public static void main(String[] a){
  is("123456","Google","G-123456 が Google の確認コードです。");
  is("482913","LINE","認証番号「482913」をLINEで入力してください。他人には教えないでください。");
  is("9041","Amazon","9041 は Amazon のワンタイムパスワード (OTP) です。");
  is("123456","","認証コード：１２３４５６（有効期限10分）");
  is("284719","Discord","Your Discord verification code is: 284719");
  is("284719","Bank","Your code: 284-719. It expires in 10 minutes.");
  is("284719","Uber","Your Uber code is 284 719. Never share it.");
  is("7KQ2XB","Steam","ログインコード 7KQ2XB を入力してください");
  is("839201","淘宝","【淘宝】验证码839201，5分钟内有效");
  is("552301","カード","ご注文番号 12345678 の認証コードは 552301 です");
  is("552301","カード","2026/12/22 14:30 利用 12,800円 認証コード 552301");
  is("552301","サポート","確認コード: 552301\nお困りの場合 0120-123-456");
  is("1234","App","パスコードは1234です");
  is(null,"Amazon","ご注文番号 12345678 を発送しました");
  is(null,"店","クーポンコード: SAVE2026 で500円引き");
  is(null,"Shop","Use promo code: SAVE20 today");
  is(null,"友達","1234 って何？");
  is(null,"銀行","12800円の入金がありました");
  is(null,"App","確認コードを送信しました");
  is(null,"予約","2026年12月22日 18:30 の予約を確認しました");
  is(null,"ログイン","ログイン番号の確認 https://example.com/123456");
  is(null,(String)null);
  System.out.println("PASS");
 }
}