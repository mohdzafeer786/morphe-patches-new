package app.morphe.extension.youtube.patches.components;

import app.morphe.extension.shared.Logger;
import app.morphe.extension.shared.patches.components.BufferAsciiStrings;
import app.morphe.extension.shared.patches.components.ContextInterface;
import app.morphe.extension.shared.patches.components.Filter;
import app.morphe.extension.shared.patches.components.StringFilterGroup;

@SuppressWarnings("unused")
public final class DescriptionSeeMoreDebugFilter extends Filter {

    public DescriptionSeeMoreDebugFilter() {
        addPathCallbacks(new StringFilterGroup(
                null,
                "see_more", "show_more", "expand", "description", "expandable_text", "inline_expander"
        ));
    }

    @Override
    public boolean isFiltered(ContextInterface contextInterface,
                              String identifier,
                              String accessibility,
                              CharSequence path,
                              byte[] buffer,
                              BufferAsciiStrings asciiStrings,
                              StringFilterGroup matchedGroup,
                              FilterContentType contentType,
                              int contentIndex) {
        Logger.printDebug(() -> "SEEMORE_DEBUG id=" + identifier + " path=" + path);
        return false;
    }
}
