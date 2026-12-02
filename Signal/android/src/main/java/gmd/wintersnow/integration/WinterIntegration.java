package gmd.wintersnow.integration;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;

/** Small client of LocalMind's user-reviewed draft contract. Each app owns its preferences. */
public final class WinterIntegration {
    private WinterIntegration() {}
    public static final String MATERIAL = "Material You", GLASS = "Liquid Glass", FLUENT = "Fluent";
    private static final String[] STYLES = {MATERIAL, GLASS, FLUENT};
    private static final String[] ENGINES = {"Выключен", "LocalMind · локальный файл", "Gemini Nano · AICore"};
    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("winter.integration", 0); }
    public static String style(Context c) { return prefs(c).getString("style", MATERIAL); }

    public static int accent(Context c, boolean dark, int fallback) {
        String style = style(c);
        if (FLUENT.equals(style)) return dark ? 0xff9bcfff : 0xff0067b8;
        if (GLASS.equals(style)) return dark ? 0xffa5edf6 : 0xff086978;
        if (Build.VERSION.SDK_INT >= 31) return c.getColor(dark ? android.R.color.system_accent1_200 : android.R.color.system_accent1_600);
        return fallback;
    }
    private static final String[] MODES = {"Как в системе", "Светлая", "Тёмная"};
    public static int mode(Context c) { return Math.max(0, Math.min(2, prefs(c).getInt("appearance",0))); }
    public static void setMode(Context c, int mode) { prefs(c).edit().putInt("appearance",mode).apply(); }
    public static boolean dark(Context c) {
        int mode = mode(c);
        return mode == 2 || mode == 0 && (c.getResources().getConfiguration().uiMode &
            android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES;
    }
    private static AlertDialog.Builder dialog(Activity a) {
        return new AlertDialog.Builder(a, dark(a) ? android.R.style.Theme_Material_Dialog_Alert :
            android.R.style.Theme_Material_Light_Dialog_Alert);
    }
    public static GradientDrawable surface(Context c, int color, int radius) {
        float dp = c.getResources().getDisplayMetrics().density;
        String theme = style(c);
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp * (FLUENT.equals(theme) ? Math.min(7, radius) : radius));
        if (GLASS.equals(theme) && Color.alpha(color) != 0 && radius > 0) {
            int highlight = Color.argb(Color.alpha(color), (Color.red(color)*4+255)/5,
                    (Color.green(color)*4+255)/5, (Color.blue(color)*4+255)/5);
            shape.setOrientation(GradientDrawable.Orientation.TL_BR);
            shape.setColors(new int[]{highlight, color});
            shape.setStroke(Math.max(1, Math.round(dp)), 0x71ffffff);
        }
        return shape;
    }
    public static void menu(Activity a, String draft, Runnable repaint) {
        int engine = prefs(a).getInt("engine",0);
        String[] items = engine == 0 ? new String[]{"Тема · " + MODES[mode(a)], "Стиль · " + style(a), "ИИ · " + ENGINES[0]}
                : new String[]{"Тема · " + MODES[mode(a)], "Стиль · " + style(a), "ИИ · " + ENGINES[engine], "Открыть чат LocalMind"};
        dialog(a).setTitle("Оформление и ИИ").setItems(items,(d,i)->{
            if (i==3) { compose(a,engine,draft); return; }
            String[] options = i==0 ? MODES : i==1 ? STYLES : ENGINES;
            int checked = i==0 ? mode(a) : i==1 ? java.util.Arrays.asList(STYLES).indexOf(style(a)) : engine;
            dialog(a).setTitle(i==0 ? "Тема" : i==1 ? "Стиль приложения" : "Локальный ИИ")
                .setSingleChoiceItems(options,checked,(choice,index)->{
                    if (i==0) setMode(a,index);
                    else if (i==1) prefs(a).edit().putString("style",STYLES[index]).apply();
                    else prefs(a).edit().putInt("engine",index).apply();
                    choice.dismiss();
                    if (i<2) repaint.run(); else menu(a,draft,repaint);
                }).setNegativeButton("Отмена",null).show();
        }).setNegativeButton("Готово",null).show();
    }
    private static void compose(Activity a,int engine,String draft) {
        Intent intent = new Intent("com.localmind.chat.COMPOSE").setPackage("com.localmind.chat.winter")
            .putExtra("backend",engine==2 ? "nano" : "file").putExtra("style",style(a));
        if (draft != null && !draft.isEmpty()) intent.putExtra(Intent.EXTRA_TEXT,draft.substring(0,Math.min(8000,draft.length())));
        try { a.startActivity(intent); }
        catch (ActivityNotFoundException e) {
            try { a.startActivity(intent.setPackage("com.localmind.chat")); return; }
            catch (ActivityNotFoundException unavailable) { /* Try the preview builds. */ }
            // The preview has its own ID so an existing LocalMind installation and its models survive.
            try { a.startActivity(intent.setPackage("com.localmind.chat.beta")); return; }
            catch (ActivityNotFoundException noBeta) { /* Check the older preview. */ }
            try { a.startActivity(intent.setPackage("com.localmind.chat.preview")); return; }
            catch (ActivityNotFoundException missingPreview) { /* Offer the install screen below. */ }
            new AlertDialog.Builder(a).setTitle("Нужен LocalMind 1.5 или новее")
                .setMessage("Установите версию с поддержкой запросов из других приложений.")
                .setNegativeButton("Закрыть",null).setPositiveButton("Открыть на GitHub",(d,w)->{
                    try { a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/ermolajkinv-creator/LocalMind/releases/tag/v1.6-winter.1"))); }
                    catch (ActivityNotFoundException ignored) { android.widget.Toast.makeText(a,"Браузер не найден",0).show(); }
                }).show();
        }
    }
}
