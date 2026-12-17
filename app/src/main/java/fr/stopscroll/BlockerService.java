package fr.stopscroll;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.graphics.Rect;
import android.os.Build;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Toast;

import java.util.List;

/**
 * Surveille uniquement Instagram et YouTube. Dès qu'un lecteur de Reels ou de
 * Shorts est visible à l'écran, le service appuie sur "Retour" à ta place.
 *
 * Exception (option) : un Reel ouvert depuis une conversation privée Instagram
 * est autorisé. Si tu fais défiler vers un autre Reel à partir de là, il est
 * bloqué et tu reviens à la conversation.
 */
public class BlockerService extends AccessibilityService {

    static final String INSTAGRAM = "com.instagram.android";
    static final String YOUTUBE = "com.google.android.youtube";

    // Lecteur Reels d'Instagram
    private static final String[] REELS_IDS = {
            "clips_viewer_view_pager",
            "clips_viewer_container",
            "clips_viewer_root",
            "clips_video_container",
    };

    // Vues qui défilent quand on passe au Reel suivant
    private static final String[] REELS_PAGER_IDS = {
            "clips_viewer_view_pager",
    };

    // Écran d'une conversation privée (la zone de saisie du message)
    private static final String[] DM_THREAD_IDS = {
            "row_thread_composer_edittext",
            "row_thread_composer_container",
            "direct_thread_composer",
            "thread_composer_edittext",
    };

    // Barre d'onglets du bas : visible hors conversation (accueil, Reels, profil…)
    private static final String[] TAB_BAR_IDS = {
            "tab_bar",
    };

    // Lecteur Shorts de YouTube
    private static final String[] SHORTS_IDS = {
            "reel_recycler",
            "reel_player_page_container",
            "reel_watch_player",
            "reel_watch_fragment_root",
    };

    private static final long COOLDOWN_MS = 900;
    private static final long TOAST_INTERVAL_MS = 4000;
    /** Délai max entre la conversation et l'ouverture du Reel. */
    private static final long DM_GRACE_MS = 2500;
    /** On ignore les défilements juste après l'ouverture (mise en place du lecteur). */
    private static final long SWIPE_IGNORE_MS = 1500;

    private long lastBack = 0;
    private long lastToast = 0;

    private long dmLastSeen = 0;       // dernière fois qu'une conversation était à l'écran
    private boolean dmReelSession = false; // un Reel ouvert depuis une conversation est autorisé
    private long dmReelSince = 0;
    private String dmReelFingerprint = null; // auteur du Reel autorisé

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getPackageName() == null) return;
        String pkg = event.getPackageName().toString();
        SharedPreferences prefs = Prefs.get(this);
        long now = SystemClock.elapsedRealtime();

        if (INSTAGRAM.equals(pkg)) {
            if (prefs.getBoolean(Prefs.BLOCK_REELS, true)) {
                handleInstagram(event, prefs.getBoolean(Prefs.ALLOW_DM_REELS, true), now);
            }
        } else if (YOUTUBE.equals(pkg)) {
            if (prefs.getBoolean(Prefs.BLOCK_SHORTS, true)) {
                AccessibilityNodeInfo root = rootFor(pkg);
                if (root != null && isAnyVisible(root, pkg, SHORTS_IDS)) {
                    block(now, Prefs.COUNT_SHORTS, "Short bloqué");
                }
            }
        }
    }

    private void handleInstagram(AccessibilityEvent event, boolean allowDm, long now) {
        // Défilement vers le Reel suivant pendant un Reel autorisé : on bloque.
        // 1re protection : un défilement vertical du lecteur pendant un Reel autorisé.
        if (dmReelSession && now - dmReelSince > SWIPE_IGNORE_MS
                && event.getEventType() == AccessibilityEvent.TYPE_VIEW_SCROLLED
                && isReelSwipe(event)) {
            endDmReel(now);
            return;
        }

        AccessibilityNodeInfo root = rootFor(INSTAGRAM);
        if (root == null) return;

        boolean reelVisible = isAnyVisible(root, INSTAGRAM, REELS_IDS);

        if (!reelVisible) {
            dmReelSession = false;
            if (isAnyVisible(root, INSTAGRAM, DM_THREAD_IDS)) {
                dmLastSeen = now;
            } else if (isAnyVisible(root, INSTAGRAM, TAB_BAR_IDS)) {
                dmLastSeen = 0; // on a quitté la conversation
            }
            return;
        }

        if (dmReelSession) {
            // 2e protection : on mémorise l'auteur du Reel autorisé. S'il change,
            // c'est qu'on est passé à un autre Reel.
            if (now - dmReelSince > SWIPE_IGNORE_MS) {
                String fp = reelFingerprint(root);
                if (fp != null) {
                    if (dmReelFingerprint == null) {
                        dmReelFingerprint = fp;
                    } else if (!fp.equals(dmReelFingerprint)) {
                        endDmReel(now);
                    }
                }
            }
            return; // le Reel envoyé en message reste autorisé
        }

        if (allowDm && dmLastSeen != 0 && now - dmLastSeen < DM_GRACE_MS) {
            dmReelSession = true;
            dmReelSince = now;
            dmReelFingerprint = null;
            return;
        }

        block(now, Prefs.COUNT_REELS, "Reel bloqué");
    }

    /** Fin du Reel autorisé : retour à la conversation. */
    private void endDmReel(long now) {
        dmReelSession = false;
        dmReelFingerprint = null;
        dmLastSeen = 0;   // le Reel suivant ne peut pas redevenir "autorisé"
        lastBack = 0;    // on ignore le délai anti-répétition : il faut réagir tout de suite
        block(now, Prefs.COUNT_REELS, "Pas de défilement après un Reel partagé");
    }

    /**
     * Un défilement vers un autre Reel : il vient du lecteur Reels, ou d'une liste
     * verticale qui occupe presque tout l'écran (le fil de Reels). La liste des
     * commentaires, plus petite, n'est pas concernée.
     */
    private boolean isReelSwipe(AccessibilityEvent event) {
        if (isFromIds(event, INSTAGRAM, REELS_PAGER_IDS)) return true;
        AccessibilityNodeInfo src = event.getSource();
        if (src == null) return false;
        String id = src.getViewIdResourceName();
        if (id != null && id.contains("clips") && !id.contains("comment")) return true;
        if (id != null && id.contains("comment")) return false;

        boolean vertical = true;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            vertical = event.getScrollDeltaY() != 0 || event.getScrollDeltaX() == 0;
        }
        Rect r = new Rect();
        src.getBoundsInScreen(r);
        int screenH = getResources().getDisplayMetrics().heightPixels;
        return vertical && src.isScrollable() && r.height() >= screenH * 0.8f;
    }

    /** Nom de l'auteur du Reel affiché (texte des vues "username"/"author" visibles). */
    private static String reelFingerprint(AccessibilityNodeInfo root) {
        StringBuilder sb = new StringBuilder();
        collect(root, sb, new int[]{0});
        return sb.length() == 0 ? null : sb.toString();
    }

    private static void collect(AccessibilityNodeInfo node, StringBuilder sb, int[] seen) {
        if (node == null || seen[0]++ > 600) return;
        String id = node.getViewIdResourceName();
        if (id != null && (id.contains("username") || id.contains("author"))
                && !id.contains("comment") && node.isVisibleToUser()) {
            CharSequence t = node.getText() != null ? node.getText() : node.getContentDescription();
            if (t != null) sb.append(t).append('|');
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            collect(node.getChild(i), sb, seen);
        }
    }

    private void block(long now, String counterKey, String label) {
        if (now - lastBack < COOLDOWN_MS) return;
        lastBack = now;
        performGlobalAction(GLOBAL_ACTION_BACK);
        Prefs.increment(this, counterKey);
        if (now - lastToast > TOAST_INTERVAL_MS) {
            lastToast = now;
            Toast.makeText(this, "🚫 " + label, Toast.LENGTH_SHORT).show();
        }
    }

    private AccessibilityNodeInfo rootFor(String pkg) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null || root.getPackageName() == null) return null;
        return pkg.equals(root.getPackageName().toString()) ? root : null;
    }

    private static boolean isFromIds(AccessibilityEvent event, String pkg, String[] ids) {
        AccessibilityNodeInfo src = event.getSource();
        if (src == null) return false;
        String name = src.getViewIdResourceName();
        if (name == null) return false;
        for (String id : ids) {
            if (name.equals(pkg + ":id/" + id)) return true;
        }
        return false;
    }

    private static boolean isAnyVisible(AccessibilityNodeInfo root, String pkg, String[] ids) {
        for (String id : ids) {
            List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByViewId(pkg + ":id/" + id);
            if (nodes == null) continue;
            for (AccessibilityNodeInfo n : nodes) {
                if (n != null && n.isVisibleToUser()) return true;
            }
        }
        return false;
    }

    @Override
    public void onInterrupt() { }
}
