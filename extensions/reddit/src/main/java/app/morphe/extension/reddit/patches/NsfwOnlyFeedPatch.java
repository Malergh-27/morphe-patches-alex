package app.morphe.extension.reddit.patches;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import app.morphe.extension.reddit.settings.Settings;
import app.morphe.extension.shared.Logger;

/**
 * Hides every feed post that is not marked NSFW.
 * <p>
 * Feed elements are Kotlin data classes, so their toString() lists every field of the post
 * and of its children. The feed elements have no NSFW field, but the media of an NSFW post
 * carries the link of its blurred preview, also when Reddit's blur setting is off.
 */
@SuppressWarnings("unused")
public final class NsfwOnlyFeedPatch {

    /**
     * Blurred preview of the post media, which Reddit only sends for NSFW and spoiler posts.
     * Other posts have "obfuscatedPath=null" or an empty path. Posts without media have no such
     * field and are hidden.
     */
    private static final Pattern NSFW_FLAG = Pattern.compile(
            "\\bobfuscatedPath=https?://"
    );

    private NsfwOnlyFeedPatch() {
    }

    @SuppressWarnings("SameReturnValue")
    public static boolean isPatchIncluded() {
        return false; // Modified during patching.
    }

    /**
     * Injection point.
     */
    public static List<?> filterFeedElements(@Nullable Object feedType, List<?> elements) {
        try {
            if (!Settings.NSFW_ONLY_FEED.get()) {
                return elements;
            }

            final int size = elements.size();
            List<Object> filtered = new ArrayList<>(size);
            Object lastHiddenPost = null;
            int lastHiddenIndex = -1;
            boolean keptPost = false;

            for (Object element : elements) {
                if (!isPost(element)) {
                    filtered.add(element); // Headers, loaders and other non-post rows.
                    continue;
                }

                if (isNsfw(element)) {
                    keptPost = true;
                    filtered.add(element);
                } else {
                    lastHiddenPost = element;
                    lastHiddenIndex = filtered.size();
                }
            }

            if (!keptPost && lastHiddenPost != null) {
                // Keep one post, so the feed is not empty and loads the next page on scroll.
                filtered.add(lastHiddenIndex, lastHiddenPost);
            }

            final int hidden = size - filtered.size();
            Logger.printDebug(() -> "NSFW-only feed: " + feedType + " hid " + hidden + " of " + size);
            return hidden == 0 ? elements : filtered;
        } catch (Exception ex) {
            Logger.printException(() -> "NSFW-only feed: filterFeedElements failure", ex);
            return elements;
        }
    }

    private static boolean isPost(Object element) {
        return element instanceof ContentTypeFilterPatch.PostElement
                || element instanceof ContentTypeFilterPatch.CrosspostElement
                || element.getClass().getSimpleName().endsWith("PostElement")
                || String.valueOf(element).startsWith("PostElement(")
                || String.valueOf(element).startsWith("CrosspostElement(");
    }

    private static boolean isNsfw(Object post) {
        return NSFW_FLAG.matcher(String.valueOf(post)).find();
    }
}
