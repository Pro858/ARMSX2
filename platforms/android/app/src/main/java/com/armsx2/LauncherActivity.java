package com.armsx2;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.app.AlertDialog;
import android.provider.DocumentsContract;
import java.util.ArrayList;
import android.app.Application;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import kr.co.iefriends.pcsx2.NativeApp;

public class LauncherActivity extends Activity {
    private static final int PICK = 1;
    private Uri iso;
    private Button play;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(Color.BLACK);
        root.setPadding(48, 48, 48, 48);

        ImageView logo = new ImageView(this);
        logo.setImageResource(getApplicationInfo().icon);
        root.addView(logo, new LinearLayout.LayoutParams(-1, 0, 1));

        Button pick = new Button(this);
        pick.setText("ISO File Seç");
        pick.setOnClickListener(v -> startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), PICK));
        root.addView(pick, new LinearLayout.LayoutParams(-1, -2));

        play = new Button(this);
        play.setText("PLAY");
        play.setOnClickListener(v -> startGame());
        root.addView(play, new LinearLayout.LayoutParams(-1, -2));
        Button settings = new Button(this);
        settings.setText("Ayarlar (BIOS)");
        settings.setOnClickListener(v -> startActivity(new Intent()
                .setClassName(getPackageName(), "com.armsx2.BootSplashActivity")));
        root.addView(settings, new LinearLayout.LayoutParams(-1, -2));
        setContentView(root);

        play.setVisibility(View.GONE);
        String saved = getPreferences(MODE_PRIVATE).getString("folder", null);
        if (saved != null) scan(Uri.parse(saved));
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != PICK || result != RESULT_OK || data == null) return;
        Uri tree = data.getData();
        getContentResolver().takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        getPreferences(MODE_PRIVATE).edit().putString("folder", tree.toString()).apply();
        scan(tree);
    }

    // Secilen qovluqdaki ISO fayllarini tapir
    private void scan(Uri tree) {
        iso = null;
        play.setVisibility(View.GONE);
        ArrayList<String> names = new ArrayList<>();
        ArrayList<Uri> uris = new ArrayList<>();
        try {
            Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(
                    tree, DocumentsContract.getTreeDocumentId(tree));
            try (Cursor c = getContentResolver().query(children, new String[]{
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME}, null, null, null)) {
                while (c != null && c.moveToNext()) {
                    String n = c.getString(1);
                    if (n.toLowerCase(java.util.Locale.ROOT).endsWith(".iso")) {
                        names.add(n);
                        uris.add(DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(0)));
                    }
                }
            }
        } catch (Exception e) {
            toast("Qovluq oxunmadi, yeniden secin");
            return;
        }
        if (uris.isEmpty()) {
            toast("Bu qovluqda ISO faylı yoxdur");
        } else if (uris.size() == 1) {
            choose(uris.get(0));
        } else {
            new AlertDialog.Builder(this).setTitle("ISO seçin")
                    .setItems(names.toArray(new String[0]), (d, w) -> choose(uris.get(w)))
                    .show();
        }
    }

    private void choose(Uri uri) {
        iso = uri;
        play.setVisibility(View.VISIBLE);
    }

    // Oyun bu tetbiqin icindeki emulyatorda acilir
    private void startGame() {
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setClassName(getPackageName(), "com.armsx2.Main");
        i.setDataAndType(iso, "application/x-iso9660-image");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        addCheatButton();
        startActivity(i);
    }

    // ---- CHEAT duymesi (GTA SA PS2) ----
    private static boolean cheatsRegistered;
    private static boolean typing;

    private void addCheatButton() {
        if (cheatsRegistered) return;
        cheatsRegistered = true;
        getApplication().registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            @Override public void onActivityResumed(Activity a) {
                if (!a.getClass().getName().equals("com.armsx2.Main")) return;
                View root = a.getWindow().getDecorView();
                if (root.findViewWithTag("cheat") != null) return;
                Button b = new Button(a);
                b.setTag("cheat");
                b.setText("CHEAT");
                b.setAlpha(0.7f);
                b.setOnClickListener(v -> showCheats(a));
                FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-2, -2,
                        Gravity.TOP | Gravity.CENTER_HORIZONTAL);
                a.addContentView(b, p);
            }
            @Override public void onActivityCreated(Activity a, Bundle b) {}
            @Override public void onActivityStarted(Activity a) {}
            @Override public void onActivityPaused(Activity a) {}
            @Override public void onActivityStopped(Activity a) {}
            @Override public void onActivitySaveInstanceState(Activity a, Bundle b) {}
            @Override public void onActivityDestroyed(Activity a) {}
        });
    }

    // U D L R = ox duymeleri, X O S T = cross, circle, square, triangle
    private static final String[][] CHEATS = {
        {"Polis ulduzlarını sil", "R1 R1 O R2 U D U D U D"},
        {"Polis heç axtarmasın", "O R O R L S T U"},
        {"Can, zireh, $250000", "R1 R2 L1 X L D R U L D R U"},
        {"Silah dəsti 1", "R1 R2 L1 R2 L D R U L D R U"},
        {"Silah dəsti 2", "R1 R2 L1 R2 L D R U L D D L"},
        {"Silah dəsti 3", "R1 R2 L1 R2 L D R U L D D D"},
        {"Sonsuz güllə", "L1 R1 S R1 L R2 R1 L S D L1 L1"},
        {"Jetpack", "L1 L2 R1 R2 U D L R L1 L2 R1 R2 U D L R"},
        {"Tank (Rhino)", "O O L1 O O O L1 L2 R1 T O T"},
    };

    private static void showCheats(Activity a) {
        String[] names = new String[CHEATS.length];
        for (int n = 0; n < names.length; n++) names[n] = CHEATS[n][0];
        new AlertDialog.Builder(a).setTitle("Hilelər")
                .setItems(names, (d, w) -> type(CHEATS[w][1].split(" ")))
                .show();
    }

    private static int code(String k) {
        switch (k) {
            case "U": return KeyEvent.KEYCODE_DPAD_UP;
            case "D": return KeyEvent.KEYCODE_DPAD_DOWN;
            case "L": return KeyEvent.KEYCODE_DPAD_LEFT;
            case "R": return KeyEvent.KEYCODE_DPAD_RIGHT;
            case "X": return KeyEvent.KEYCODE_BUTTON_A;
            case "O": return KeyEvent.KEYCODE_BUTTON_B;
            case "S": return KeyEvent.KEYCODE_BUTTON_X;
            case "T": return KeyEvent.KEYCODE_BUTTON_Y;
            case "L1": return KeyEvent.KEYCODE_BUTTON_L1;
            case "L2": return KeyEvent.KEYCODE_BUTTON_L2;
            case "R1": return KeyEvent.KEYCODE_BUTTON_R1;
            default: return KeyEvent.KEYCODE_BUTTON_R2;
        }
    }

    // Duymeleri novbe ile basib buraxir
    private static void type(String[] keys) {
        if (typing) return;
        typing = true;
        Handler h = new Handler(Looper.getMainLooper());
        long t = 500;
        for (String k : keys) {
            int c = code(k);
            h.postDelayed(() -> NativeApp.setPadButton(c, 0, true), t);
            h.postDelayed(() -> NativeApp.setPadButton(c, 0, false), t + 90);
            t += 180;
        }
        h.postDelayed(() -> typing = false, t);
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }
}
