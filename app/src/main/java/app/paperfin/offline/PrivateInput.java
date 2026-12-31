package app.paperfin.offline;

import android.content.Context;
import android.os.Bundle;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.textclassifier.TextClassifier;
import android.widget.EditText;

/** Use Android clipboard commands without adding a clipboard listener or history. */
class PrivateInput extends EditText {
    PrivateInput(Context context) {
        super(context);
        setTextClassifier(TextClassifier.NO_OP);
        setSaveEnabled(false);
        ActionMode.Callback local = new ActionMode.Callback() {
            public boolean onCreateActionMode(ActionMode mode, Menu menu) { return trim(menu); }
            public boolean onPrepareActionMode(ActionMode mode, Menu menu) { return trim(menu); }
            private boolean trim(Menu menu) {
                for(int i=menu.size()-1;i>=0;i--) {
                    int id=menu.getItem(i).getItemId();
                    if(!localAction(id)) menu.removeItem(id);
                }
                return menu.size()>0;
            }
            public boolean onActionItemClicked(ActionMode mode, MenuItem item) {
                return !localAction(item.getItemId());
            }
            public void onDestroyActionMode(ActionMode mode) {}
        };
        setCustomSelectionActionModeCallback(local);
        setCustomInsertionActionModeCallback(local);
    }
    private static boolean pasteAction(int id) {
        return id==android.R.id.paste || id==android.R.id.pasteAsPlainText;
    }
    private boolean editable() {
        return isEnabled() && getKeyListener()!=null;
    }
    private boolean localAction(int id) {
        if(id==android.R.id.copy) return isEnabled() && hasSelection();
        if(id==android.R.id.cut) return editable() && hasSelection();
        if(pasteAction(id)) return editable();
        return id==android.R.id.selectAll || id==android.R.id.undo || id==android.R.id.redo;
    }
    @Override public boolean onTextContextMenuItem(int id) {
        // Both the insertion menu and keyboards such as PaperMoth use this route.
        // Let Android insert plain text at the selection, respecting input filters.
        if(pasteAction(id)) return editable() && super.onTextContextMenuItem(android.R.id.pasteAsPlainText);
        return localAction(id) && super.onTextContextMenuItem(id);
    }
    @Override public boolean onDragEvent(DragEvent event) { return false; }
    @Override public boolean performAccessibilityAction(int action,Bundle args) {
        if(action==AccessibilityNodeInfo.ACTION_COPY)
            return isFocused() && onTextContextMenuItem(android.R.id.copy);
        if(action==AccessibilityNodeInfo.ACTION_CUT)
            return isFocused() && onTextContextMenuItem(android.R.id.cut);
        if(action==AccessibilityNodeInfo.ACTION_PASTE)
            return isFocused() && onTextContextMenuItem(android.R.id.paste);
        return super.performAccessibilityAction(action,args);
    }
}
