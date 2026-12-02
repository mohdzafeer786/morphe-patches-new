package app.morphe.patches.youtube.layout.hide.descriptionseemore

import app.morphe.patcher.patch.patch
import app.morphe.patches.shared.misc.litho.filter.addLithoFilter
import app.morphe.patches.youtube.misc.litho.filter.lithoFilterPatch
import app.morphe.patches.youtube.shared.Constants.COMPATIBILITY_YOUTUBE

private const val EXTENSION_FILTER =
    "Lapp/morphe/extension/youtube/patches/components/DescriptionSeeMoreDebugFilter;"

@Suppress("unused")
val hideDescriptionSeeMorePatch = patch(
    name = "Hide description See more",
    description = "Hides the See more button in the video description."
) {
    dependsOn(lithoFilterPatch)

    compatibleWith(COMPATIBILITY_YOUTUBE)

    execute {
        addLithoFilter(EXTENSION_FILTER)
    }
}
