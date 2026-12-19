package com.hammad.rm12gamespacebridge;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Minimal status screen for RM12 GameSpace Bridge (no extra bloat). */
public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        boolean active = ModuleStatus.isActive();

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#0B0E14"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        root.setPadding(pad, dp(42), pad, pad);

        TextView title = makeText("RM12 GameSpace Bridge", 22f, Color.WHITE, true);
        root.addView(title);

        TextView sub = makeText(
                "Standalone LSPosed Bridge for RM12 Pro+ (12.0.21) GameSpace Suite on NX789J (A16)",
                13f, Color.parseColor("#98A4B8"), false);
        setBottomMargin(sub, 16);
        root.addView(sub);

        LinearLayout statusCard = makeCard(active ? "#102A1E" : "#2D1418", active ? "#24B47E" : "#E05260");
        statusCard.addView(makeText(
                active ? "LSPosed Module Status: ACTIVE" : "LSPosed Module Status: INACTIVE",
                16f, active ? Color.parseColor("#5FE3A1") : Color.parseColor("#FF808B"), true));
        statusCard.addView(makeText(
                active
                        ? "Framework, GameSpace, GameAssist & RedMagic Moments hooks are enabled."
                        : "Enable this module in LSPosed, tick the 4 required scopes below, and reboot.",
                13f, Color.parseColor("#D8E0EB"), false));
        setBottomMargin(statusCard, 14);
        root.addView(statusCard);

        LinearLayout scopeCard = makeCard("#131924", "#273142");
        scopeCard.addView(makeText("Required LSPosed Scope", 15f, Color.WHITE, true));
        scopeCard.addView(makeText(
                "• System Framework (android)\n"
                        + "• Game Space (cn.nubia.gamelauncher)\n"
                        + "• Game Assist (cn.nubia.gameassist)\n"
                        + "• RedMagic Moments (cn.nubia.gamehighlights)",
                13f, Color.parseColor("#C2CCDC"), false));
        setBottomMargin(scopeCard, 14);
        root.addView(scopeCard);

        LinearLayout ksuCard = makeCard("#1B1710", "#D99B26");
        ksuCard.addView(makeText("KernelSU / SukiSU Setup (Prevents Black Screen)", 15f, Color.parseColor("#FFD166"), true));
        ksuCard.addView(makeText(
                "• KernelSU / SukiSU Manager → Settings → Unmount modules (by default) → OFF\n"
                        + "• Or keep global unmount ON for banking apps: Superuser → ⋮ Show system apps → Game Space, Game Assist & RM12 gaming apps → Custom profile → Unmount modules = OFF (without granting root)\n"
                        + "• SuSFS / ZygiskSU / hybrid_mount: make sure cn.nubia.gamelauncher and RM12 gaming apps are NOT unmounted, then Reboot.",
                13f, Color.parseColor("#E6DCC8"), false));
        setBottomMargin(ksuCard, 14);
        root.addView(ksuCard);

        LinearLayout featuresCard = makeCard("#131924", "#273142");
        featuresCard.addView(makeText("Included Bridges", 15f, Color.WHITE, true));
        featuresCard.addView(makeText(
                "1. Scoped RM12 gaming signature & platform SELinux trust (85FE217E -> platform_app)\n"
                        + "2. Hidden-API exemption for RM12 gaming system apps\n"
                        + "3. Real-time FPS (sde-crtc-0) & GPU clock sysfs fallbacks\n"
                        + "4. SM8750-AC Energy Cube Custom Mode (1200 MHz GPU, 4.47 / 3.53 GHz CPU)\n"
                        + "5. Diablo / Custom -> Balance 832 MHz GPU stick fix\n"
                        + "6. Landscape Balance pill margin alignment & all Game Space plugins unlock\n"
                        + "7. Hardened dual shoulder-trigger 1.2s hold-to-launch Game Space\n"
                        + "8. RedMagic Moments (RM12 TopService$q) type-10 recording fix",
                13f, Color.parseColor("#C2CCDC"), false));
        setBottomMargin(featuresCard, 14);
        root.addView(featuresCard);

        LinearLayout testedCard = makeCard("#131924", "#273142");
        testedCard.addView(makeText("Tested Environment", 15f, Color.WHITE, true));
        testedCard.addView(makeText(
                "Tested on RedMagic 10S Pro (NX789J) running RedMagicOS 11.0.5 EU & 11.0.12–11.0.13 CN (Android 16 / SDK 36). "
                        + "Perform a full Restart after enabling all 4 LSPosed scopes and disabling Unmount modules.",
                13f, Color.parseColor("#C2CCDC"), false));
        root.addView(testedCard);

        scroll.addView(root);
        setContentView(scroll);
    }

    private LinearLayout makeCard(String fillHex, String strokeHex) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = dp(14);
        box.setPadding(p, p, p, p);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor(fillHex));
        bg.setCornerRadius(dp(12));
        bg.setStroke(dp(1), Color.parseColor(strokeHex));
        box.setBackground(bg);
        return box;
    }

    private TextView makeText(String txt, float sp, int color, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(txt);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(color);
        if (bold) {
            tv.setTypeface(Typeface.DEFAULT_BOLD);
            setBottomMargin(tv, 4);
        }
        return tv;
    }

    private void setBottomMargin(android.view.View v, int dpVal) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(dpVal);
        v.setLayoutParams(lp);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
