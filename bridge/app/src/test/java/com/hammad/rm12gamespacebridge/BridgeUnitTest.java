package com.hammad.rm12gamespacebridge;

import android.widget.RelativeLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class BridgeUnitTest {

    @Test
    public void scopedTrustPackagesAndCertPrefix() {
        assertEquals("85FE217EAF539FC3", FrameworkBridge.RM12_CERT_PREFIX);
        assertEquals(19, FrameworkBridge.RM12_GAMING_PKGS.size());
        assertTrue(FrameworkBridge.RM12_GAMING_PKGS.contains("cn.nubia.gamelauncher"));
        assertTrue(FrameworkBridge.RM12_GAMING_PKGS.contains("cn.nubia.gameassist"));
        assertTrue(FrameworkBridge.RM12_GAMING_PKGS.contains("cn.nubia.gamehighlights"));
        assertFalse(FrameworkBridge.RM12_GAMING_PKGS.contains("com.android.systemui"));
        assertFalse(FrameworkBridge.RM12_GAMING_PKGS.contains("com.zte.mifavor.launcher"));
    }

    @Test
    public void energyCubeFreqMergePreservesUnitsAndAdds1200And4473() {
        List<String> gpu = FrameworkBridge.mergeHardwareFreqList(
                Arrays.asList("1100", "1050", "900", "700"),
                new int[]{1200, 1100, 1050, 900, 700, 160},
                false);
        assertEquals("1200", gpu.get(0));
        assertEquals("160", gpu.get(gpu.size() - 1));

        List<String> ghz = FrameworkBridge.mergeHardwareFreqList(
                Arrays.asList("3.53GHz", "4.32GHz"),
                new int[]{4473600},
                true);
        assertEquals(Arrays.asList("3.53GHz", "4.32GHz", "4.47GHz"), ghz);

        List<String> mhz = FrameworkBridge.mergeHardwareFreqList(
                Arrays.asList("800MHz", "1100MHz"),
                new int[]{1200},
                false);
        assertEquals(Arrays.asList("800MHz", "1100MHz", "1200MHz"), mhz);
    }

    @Test
    public void balanceGpuBounceAndShoulderWakeGuards() {
        assertTrue(FrameworkBridge.shouldBounceBalanceReset(4, 2));
        assertTrue(FrameworkBridge.shouldBounceBalanceReset(5, 2));
        assertFalse(FrameworkBridge.shouldBounceBalanceReset(1, 2));
        assertFalse(FrameworkBridge.shouldBounceBalanceReset(4, 1));

        assertTrue(FrameworkBridge.isShoulderLaunchFeatureOn("true"));
        assertFalse(FrameworkBridge.isShoulderLaunchFeatureOn("false"));

        assertTrue(FrameworkBridge.shouldKeepShoulderAwake(true, 1, true, false));
        assertTrue(FrameworkBridge.shouldKeepShoulderAwake(true, 1, true, false, false));
        assertFalse(FrameworkBridge.shouldKeepShoulderAwake(true, 1, true, false, true));
        assertFalse(FrameworkBridge.shouldKeepShoulderAwake(true, 0, true, false, false));
        assertFalse(FrameworkBridge.shouldKeepShoulderAwake(true, 1, true, true, false));

        assertTrue(FrameworkBridge.shouldRewriteTgkModeWrite(2, 137, true));
        assertTrue(FrameworkBridge.shouldRewriteTgkModeWrite(2, 138, true));
        assertFalse(FrameworkBridge.shouldRewriteTgkModeWrite(2, 137, false));
        assertFalse(FrameworkBridge.shouldRewriteTgkModeWrite(1, 137, true));
        assertFalse(FrameworkBridge.shouldRewriteTgkModeWrite(2, 99, true));
    }

    @Test
    public void gameLauncherAndGameAssistHelpersWork() {
        assertEquals("", GameLauncherBridge.emptyBlacklistForType(String.class));
        assertArrayEquals(new String[0], (String[]) GameLauncherBridge.emptyBlacklistForType(String[].class));
        assertTrue(GameLauncherBridge.emptyBlacklistForType(List.class) instanceof List);
        assertTrue(GameLauncherBridge.emptyBlacklistForType(Set.class) instanceof Set);

        RelativeLayout.LayoutParams lp = new RelativeLayout.LayoutParams(100, 40);
        lp.leftMargin = 0;
        lp.bottomMargin = 12;
        lp.addRule(RelativeLayout.BELOW, 123);
        lp.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
        assertTrue(GameAssistBridge.fixBalanceLayoutParams(lp, 180));
        assertEquals(180, lp.leftMargin);
        assertEquals(0, lp.bottomMargin);
        assertFalse(GameAssistBridge.fixBalanceLayoutParams(lp, 180));

        List<String> orig = new ArrayList<>(Arrays.asList("game_bar", "custom_aim"));
        List<String> expanded = GameAssistBridge.withAllPlugins(orig, null, null);
        assertNotNull(expanded);
        assertTrue(expanded.contains("sound_effect"));

        Object plat = new String("plat_sig");
        Object equalCopy = new String("plat_sig");
        Object other = new String("other_sig");
        assertTrue(FrameworkBridge.isPlatformSigningDetails(plat, plat));
        assertTrue(FrameworkBridge.isPlatformSigningDetails(equalCopy, plat));
        assertFalse(FrameworkBridge.isPlatformSigningDetails(other, plat));
        assertFalse(FrameworkBridge.isPlatformSigningDetails(null, plat));

        List<String> filtered = FrameworkBridge.filterUnavailableRm12QnnNativeLibs(
                Arrays.asList("libQnnHtp.so", "libcdsprpc.so", "libQnnSystem.so"));
        assertEquals(Arrays.asList("libcdsprpc.so"), filtered);
        assertNull(FrameworkBridge.filterUnavailableRm12QnnNativeLibs(Arrays.asList("libcdsprpc.so")));
    }

    @Test
    public void entryHandlesVectorAndClassicSystemServerProcessNames() {
        assertTrue(Entry.shouldHandlePackage("android", "android"));
        assertTrue(Entry.shouldHandlePackage("android", "system"));
        assertTrue(Entry.shouldHandlePackage("android", "system_server"));
        assertTrue(Entry.shouldHandlePackage("android", null));
        assertTrue(Entry.shouldHandlePackage("cn.nubia.gamelauncher", "com.nubia.tgkservice"));
        assertFalse(Entry.shouldHandlePackage("com.android.systemui", "com.android.systemui:other"));
        assertFalse(Entry.shouldHandlePackage(null, "system"));
    }
}
