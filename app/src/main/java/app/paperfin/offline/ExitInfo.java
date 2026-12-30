package app.paperfin.offline;

import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.Context;
import android.text.format.DateFormat;
import java.util.Date;
import java.util.List;

/** API 30+. Read only our own most recent reason and timestamp on explicit request. */
final class ExitInfo {
    static String summary(Context context) {
        try {
            ActivityManager am=context.getSystemService(ActivityManager.class);
            List<ApplicationExitInfo> history=am.getHistoricalProcessExitReasons(context.getPackageName(),0,1);
            if(history.isEmpty()) return "No previous process exit recorded for this app.";
            ApplicationExitInfo last=history.get(0);
            Date when=new Date(last.getTimestamp());
            return DateFormat.getMediumDateFormat(context).format(when)+"  ·  "+
                    DateFormat.getTimeFormat(context).format(when)+"\n"+reason(last.getReason());
        } catch (RuntimeException unavailable) {
            return "This device could not provide an exit record.";
        }
    }

    private static String reason(int code) {
        switch(code) {
            case ApplicationExitInfo.REASON_CRASH: return "App crash";
            case ApplicationExitInfo.REASON_CRASH_NATIVE: return "Native crash";
            case ApplicationExitInfo.REASON_ANR: return "App stopped responding";
            case ApplicationExitInfo.REASON_LOW_MEMORY: return "Android needed more memory";
            case ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE: return "High resource use";
            case ApplicationExitInfo.REASON_INITIALIZATION_FAILURE: return "Startup failure";
            case ApplicationExitInfo.REASON_USER_REQUESTED: return "User request or system action";
            case ApplicationExitInfo.REASON_USER_STOPPED: return "Android user profile stopped";
            case ApplicationExitInfo.REASON_PACKAGE_UPDATED: return "App update";
            case ApplicationExitInfo.REASON_PACKAGE_STATE_CHANGE: return "App component changed";
            case ApplicationExitInfo.REASON_EXIT_SELF: return "App ended its own process";
            case ApplicationExitInfo.REASON_SIGNALED: return "Process ended by a signal";
            default: return "Other or unknown reason ("+code+")";
        }
    }
}
