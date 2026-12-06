package app.morphe.patches.reddit.layout.nsfwonly

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.patch
import app.morphe.patches.reddit.layout.contenttypefilter.contentTypeFilterPatch
import app.morphe.patches.reddit.layout.flair.FeedElementProcessorFingerprint
import app.morphe.patches.reddit.misc.settings.settingsPatch
import app.morphe.patches.reddit.shared.Constants.COMPATIBILITY_REDDIT
import app.morphe.util.setExtensionIsPatchIncluded

private const val EXTENSION_CLASS =
    "Lapp/morphe/extension/reddit/patches/NsfwOnlyFeedPatch;"

@Suppress("unused")
val nsfwOnlyFeedPatch = patch(
    name = "NSFW-only feed",
    description = "Adds an option to hide every post that is not marked NSFW in the feeds."
) {
    compatibleWith(COMPATIBILITY_REDDIT)

    // Content-type filter marks post and crosspost elements with interfaces this patch also uses.
    dependsOn(settingsPatch, contentTypeFilterPatch)

    execute {
        // Same hook as the Content-type filter: the feed type and the elements of each feed page.
        FeedElementProcessorFingerprint.method.addInstructions(
            0,
            """
                invoke-static/range { p1 .. p2 }, $EXTENSION_CLASS->filterFeedElements(Ljava/lang/Object;Ljava/util/List;)Ljava/util/List;
                move-result-object p2
            """
        )

        setExtensionIsPatchIncluded(EXTENSION_CLASS)
    }
}
