package app.paperfin.offline;

import android.content.Context;
import android.os.Bundle;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.textclassifier.TextClassifier;
import android.widget.EditText;

/** Keep selection actions local. The Android keyboard is a separate trust boundary. */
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
    private static boolean localAction(int id) {
        return id==android.R.id.selectAll || id==android.R.id.undo || id==android.R.id.redo;
    }
    @Override public boolean onTextContextMenuItem(int id) {
        return localAction(id) && super.onTextContextMenuItem(id);
    }
    @Override public boolean onDragEvent(DragEvent event) { return false; }
    @Override public boolean performAccessibilityAction(int action,Bundle args) {
        if(action==AccessibilityNodeInfo.ACTION_COPY || action==AccessibilityNodeInfo.ACTION_CUT
            || action==AccessibilityNodeInfo.ACTION_PASTE) return false;
        return super.performAccessibilityAction(action,args);
    }
}
