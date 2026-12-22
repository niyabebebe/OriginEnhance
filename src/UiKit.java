package local.origin.enhance;

import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

/** Unified light/dark Material 3 & OriginOS-inspired UI helpers (Java 8, zero deps). */
final class UiKit {
 final Context c;
 final boolean dark;
 final int bg, card, elevated, ink, sub, accent, onAccent, tint, divider;
 final int okBg, okFg, warnBg, warnFg, errBg, errFg, mutedBg, mutedFg;

 UiKit(Context ctx) {
  c = ctx;
  dark = (ctx.getResources().getConfiguration().uiMode & 48) == 32;
  bg = p("#F4F6FA", "#0E1117");
  card = p("#FFFFFF", "#171C24");
  elevated = p("#EEF2F8", "#202733");
  ink = p("#141923", "#E8EDF5");
  sub = p("#5A6577", "#9AA5B8");
  accent = p("#2463EB", "#79A8FF");
  onAccent = p("#FFFFFF", "#061D42");
  tint = p("#E6EEFF", "#1A2E52");
  divider = p("#E5EAF2", "#27303F");
  okBg = p("#E3F6EC", "#143524");
  okFg = p("#127A43", "#6CE0A0");
  warnBg = p("#FFF3DC", "#3B2B11");
  warnFg = p("#A66000", "#FFCB6B");
  errBg = p("#FDE8E8", "#3E191B");
  errFg = p("#C52828", "#FF8A8A");
  mutedBg = p("#ECEFF5", "#252C38");
  mutedFg = p("#636E80", "#8E99AD");
 }

 private int p(String day, String night) {
  return Color.parseColor(dark ? night : day);
 }

 int dp(int n) {
  return Math.round(n * c.getResources().getDisplayMetrics().density);
 }

 GradientDrawable round(int fill, int radiusDp) {
  GradientDrawable d = new GradientDrawable();
  d.setColor(fill);
  d.setCornerRadius(dp(radiusDp));
  return d;
 }

 GradientDrawable stroke(int fill, int strokeColor, int radiusDp) {
  GradientDrawable d = round(fill, radiusDp);
  d.setStroke(Math.max(1, dp(1)), strokeColor);
  return d;
 }

 RippleDrawable ripple(int fill, int radiusDp) {
  return new RippleDrawable(ColorStateList.valueOf(dark ? 0x28FFFFFF : 0x1A000000), round(fill, radiusDp), null);
 }

 LinearLayout card(LinearLayout parent, int topDp) {
  LinearLayout box = new LinearLayout(c);
  box.setOrientation(LinearLayout.VERTICAL);
  box.setPadding(dp(16), dp(14), dp(16), dp(14));
  box.setBackground(stroke(card, divider, 20));
  LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
  lp.topMargin = dp(topDp);
  parent.addView(box, lp);
  return box;
 }

 TextView section(LinearLayout parent, String title, int topDp) {
  TextView v = new TextView(c);
  v.setText(title);
  v.setTextSize(13);
  v.setTextColor(accent);
  v.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
  LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
  lp.topMargin = dp(topDp);
  lp.leftMargin = dp(6);
  lp.bottomMargin = dp(6);
  parent.addView(v, lp);
  return v;
 }

 TextView text(LinearLayout parent, String s, int sp, int color, boolean bold, int topDp) {
  TextView v = new TextView(c);
  v.setText(s);
  v.setTextSize(sp);
  v.setTextColor(color);
  v.setLineSpacing(dp(2), 1f);
  v.setIncludeFontPadding(false);
  if (bold) v.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
  LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
  lp.topMargin = dp(topDp);
  parent.addView(v, lp);
  return v;
 }

 TextView pill(String label, int bgColor, int fgColor) {
  TextView v = new TextView(c);
  v.setText(label);
  v.setTextSize(11);
  v.setTextColor(fgColor);
  v.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
  v.setPadding(dp(9), dp(3), dp(9), dp(3));
  v.setBackground(round(bgColor, 99));
  v.setSingleLine(true);
  return v;
 }

 TextView statusPill(String label, int tone) {
  // tone: 0=muted, 1=ok, 2=warn, 3=err, 4=accent
  if (tone == 1) return pill(label, okBg, okFg);
  if (tone == 2) return pill(label, warnBg, warnFg);
  if (tone == 3) return pill(label, errBg, errFg);
  if (tone == 4) return pill(label, tint, accent);
  return pill(label, mutedBg, mutedFg);
 }

 void divider(LinearLayout parent) {
  View d = new View(c);
  d.setBackgroundColor(divider);
  LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(1)));
  lp.topMargin = dp(6);
  lp.bottomMargin = dp(6);
  parent.addView(d, lp);
 }

 LinearLayout row(LinearLayout parent, String glyph, int badgeBg, int badgeFg,
                  String title, String subtitle, String rightBadge, int badgeTone,
                  View.OnClickListener onClick) {
  LinearLayout r = new LinearLayout(c);
  r.setOrientation(LinearLayout.HORIZONTAL);
  r.setGravity(Gravity.CENTER_VERTICAL);
  r.setPadding(dp(6), dp(10), dp(6), dp(10));
  r.setBackground(ripple(Color.TRANSPARENT, 14));
  r.setOnClickListener(onClick);

  TextView icon = new TextView(c);
  icon.setText(glyph);
  icon.setTextSize(16);
  icon.setTextColor(badgeFg);
  icon.setGravity(Gravity.CENTER);
  icon.setBackground(round(badgeBg, 12));
  LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(38), dp(38));
  ilp.rightMargin = dp(12);
  r.addView(icon, ilp);

  LinearLayout mid = new LinearLayout(c);
  mid.setOrientation(LinearLayout.VERTICAL);
  TextView t = new TextView(c);
  t.setText(title);
  t.setTextSize(15);
  t.setTextColor(ink);
  t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
  t.setMaxLines(1);
  t.setEllipsize(TextUtils.TruncateAt.END);
  mid.addView(t);
  if (subtitle != null && !subtitle.isEmpty()) {
   TextView s = new TextView(c);
   s.setText(subtitle);
   s.setTextSize(12);
   s.setTextColor(sub);
   s.setMaxLines(2);
   s.setEllipsize(TextUtils.TruncateAt.END);
   LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
   slp.topMargin = dp(2);
   mid.addView(s, slp);
  }
  r.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));

  if (rightBadge != null && !rightBadge.isEmpty()) {
   TextView b = statusPill(rightBadge, badgeTone);
   LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-2, -2);
   blp.leftMargin = dp(8);
   r.addView(b, blp);
  }

  TextView chev = new TextView(c);
  chev.setText("›");
  chev.setTextSize(20);
  chev.setTextColor(sub);
  LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-2, -2);
  clp.leftMargin = dp(8);
  r.addView(chev, clp);

  parent.addView(r, new LinearLayout.LayoutParams(-1, -2));
  return r;
 }

 Button button(LinearLayout parent, String label, boolean primary, int topDp, View.OnClickListener action) {
  Button b = new Button(c);
  b.setAllCaps(false);
  b.setText(label);
  b.setTextSize(14);
  b.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
  b.setTextColor(primary ? onAccent : accent);
  b.setBackground(ripple(primary ? accent : tint, 14));
  b.setPadding(dp(16), 0, dp(16), 0);
  b.setOnClickListener(action);
  LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(44));
  lp.topMargin = dp(topDp);
  parent.addView(b, lp);
  return b;
 }

 Button compactButton(LinearLayout parent, String label, boolean primary, float weight, View.OnClickListener action) {
  Button b = new Button(c);
  b.setAllCaps(false);
  b.setText(label);
  b.setTextSize(13);
  b.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
  b.setTextColor(primary ? onAccent : accent);
  b.setBackground(ripple(primary ? accent : tint, 12));
  b.setPadding(dp(10), 0, dp(10), 0);
  b.setOnClickListener(action);
  LinearLayout.LayoutParams lp = weight > 0 ? new LinearLayout.LayoutParams(0, dp(40), weight) : new LinearLayout.LayoutParams(-2, dp(40));
  parent.addView(b, lp);
  return b;
 }

 EditText searchBox(LinearLayout parent, String hint) {
  EditText e = new EditText(c);
  e.setSingleLine(true);
  e.setHint(hint);
  e.setTextSize(14);
  e.setTextColor(ink);
  e.setHintTextColor(sub);
  e.setPadding(dp(14), dp(10), dp(14), dp(10));
  e.setBackground(stroke(elevated, divider, 14));
  parent.addView(e, new LinearLayout.LayoutParams(-1, -2));
  return e;
 }

 CheckBox check(LinearLayout parent, String label, boolean checked) {
  CheckBox cb = new CheckBox(c);
  cb.setText(label);
  cb.setTextSize(14);
  cb.setTextColor(ink);
  cb.setChecked(checked);
  cb.setPadding(dp(6), dp(6), dp(6), dp(6));
  parent.addView(cb, new LinearLayout.LayoutParams(-1, -2));
  return cb;
 }

 ScrollView scroll(View child) {
  ScrollView s = new ScrollView(c);
  s.addView(child);
  return s;
 }

 Switch switchRow(LinearLayout parent, String title, String subtitle, boolean checked,
                  android.widget.CompoundButton.OnCheckedChangeListener listener) {
  LinearLayout r = new LinearLayout(c);
  r.setOrientation(LinearLayout.HORIZONTAL);
  r.setGravity(Gravity.CENTER_VERTICAL);
  r.setPadding(dp(4), dp(8), dp(4), dp(8));
  r.setBackground(ripple(Color.TRANSPARENT, 12));

  LinearLayout mid = new LinearLayout(c);
  mid.setOrientation(LinearLayout.VERTICAL);
  TextView t = new TextView(c);
  t.setText(title);
  t.setTextSize(15);
  t.setTextColor(ink);
  t.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
  mid.addView(t);
  if (subtitle != null && !subtitle.isEmpty()) {
   TextView s = new TextView(c);
   s.setText(subtitle);
   s.setTextSize(12);
   s.setTextColor(sub);
   LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
   slp.topMargin = dp(2);
   mid.addView(s, slp);
  }
  r.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));

  Switch sw = new Switch(c);
  sw.setChecked(checked);
  sw.setThumbTintList(ColorStateList.valueOf(onAccent));
  sw.setTrackTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked}, {}}, new int[]{accent, sub}));
  sw.setOnCheckedChangeListener(listener);
  LinearLayout.LayoutParams swlp = new LinearLayout.LayoutParams(-2, -2);
  swlp.leftMargin = dp(12);
  r.addView(sw, swlp);

  r.setOnClickListener(v -> sw.toggle());
  parent.addView(r, new LinearLayout.LayoutParams(-1, -2));
  return sw;
 }

 AlertDialog showSheet(AlertDialog.Builder b, boolean fullHeight) {
  AlertDialog d = b.show();
  if (d.getWindow() != null) {
   d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN);
   d.getWindow().setLayout(-1, fullHeight ? -1 : -2);
  }
  return d;
 }
}
