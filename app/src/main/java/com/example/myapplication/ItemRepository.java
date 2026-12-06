package com.example.myapplication;

import android.os.Handler;
import android.os.Looper;

import java.util.ArrayList;

// כל המציאות של האפליקציה נמצאות כאן, במקום אחד.
// static = משותף לכל המסכים, ושורד סיבוב מסך (נמחק רק כשהאפליקציה נסגרת).
// ביחידה 8 המחלקה הזו תשמור ב-Firestore, ושאר הקוד כמעט לא ישתנה. זו הפרדה בין לוגיקה לתצוגה
public class ItemRepository {


    private static final ArrayList<FoundItem> items = new ArrayList<>();
    private static boolean loaded = false;
    private static boolean loading = false;
    // מי מחכה לסוף הטעינה. אחרי סיבוב מסך זה המסך החדש, לא הישן
    private static Runnable onLoaded;

    public static boolean isLoaded() {
        return loaded;
    }
    public static void loadDemoItems(Runnable whenDone) {
        if (loaded) {
            if (whenDone != null) {
                whenDone.run();
            }
            return;
        }

        onLoaded = whenDone;

        if (loading) {
            return;
        }

        loading = true;
        new Thread(() -> {
            ArrayList<FoundItem> demo = buildDemoItems();
            mainHandler.post(() -> {
                items.addAll(demo);
                loaded = true;
                loading = false;
                if (onLoaded != null) {
                    onLoaded.run();
                    onLoaded = null;
                }
            });
        }).start();
    }

    // שלב 4, TODO 2: טעינת המציאות "מהשרת" ב-Thread נפרד.
    // ביחידה 8 Firestore יעבוד בדיוק כך: מבקשים, ממשיכים, ומקבלים תשובה ב-callback
    public static void loadDemoItems(Runnable whenDone) {
        // א. אם loaded: מריצים את whenDone מיד ויוצאים.
        // ב. שומרים את whenDone ב-onLoaded (אחרי סיבוב, המסך החדש מחליף את הישן).
        // ג. אם loading: יוצאים (לא פותחים Thread שני). אחרת: loading = true

        Handler mainHandler = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            // ברקע: מדמה הורדה איטית. כאן אסור לגעת ב-Views וגם לא ב-items
            ArrayList<FoundItem> demo = new ArrayList<>();
            try {
                Thread.sleep(1500);
            } catch (InterruptedException e) {
                return;
            }
            demo.add(demoItem("בקבוק מים כחול", "אולם ספורט", "", "https://picsum.photos/id/1060/400/300", 7));
            demo.add(demoItem("מטען לטלפון", "ספרייה", "0521112233", "https://picsum.photos/id/0/400/300", 95));
            demo.add(demoItem("משקפי שמש", "חצר", "", "https://picsum.photos/id/1011/400/300", 60 * 26));

            // ד. חזרה ל-UI Thread עם mainHandler.post. שם: מוסיפים את demo לסוף items,
            //    loaded = true, loading = false, ומריצים את onLoaded (אם הוא לא null) ומאפסים אותו
        }).start();
    }

    private static FoundItem demoItem(String title, String location, String phone, String url, int minutesAgo) {
        FoundItem item = new FoundItem(title, location, phone, url);
        item.setMinutesAgo(minutesAgo);
        return item;
    }

    // החדש ביותר נכנס ראשון
    public static void add(FoundItem item) {
        items.add(0, item);
    }

    public static ArrayList<FoundItem> getAll() {
        return items;
    }

    public static int size() {
        return items.size();
    }

    public static void remove(FoundItem item) {
        items.remove(item);
    }

    public static int countOpen() {
        int open = 0;
        for (FoundItem item : items) {
            if (!item.isReturned()) {
                open++;
            }
        }
        return open;
    }

    // null אם עוד אין דיווחים
    public static FoundItem getLatest() {
        if (items.isEmpty()) {
            return null;
        }
        return items.get(0);
    }
}
