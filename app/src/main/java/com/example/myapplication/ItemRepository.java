package com.example.myapplication;

import java.util.ArrayList;

// כל המציאות של האפליקציה נמצאות כאן, במקום אחד.
// static = משותף לכל המסכים, ושורד סיבוב מסך (נמחק רק כשהאפליקציה נסגרת).
// ביחידה 8 המחלקה הזו תשמור ב-Firestore, ושאר הקוד כמעט לא ישתנה. זו הפרדה בין לוגיקה לתצוגה
public class ItemRepository {

    private static final ArrayList<FoundItem> items = new ArrayList<>();
    private static boolean seeded = false;

    // שלב 3: כמה מציאות לדוגמה, כדי שהרשימה לא תהיה ריקה בהרצה הראשונה.
    // seeded מונע הוספה כפולה כשהמסך נבנה מחדש (סיבוב מסך)
    public static void seedDemoItems() {
        if (seeded) {
            return;
        }
        seeded = true;
        items.add(new FoundItem("בקבוק מים כחול", "אולם ספורט", "", "https://picsum.photos/id/1060/400/300"));
        items.add(new FoundItem("מטען לטלפון", "ספרייה", "0521112233", "https://picsum.photos/id/0/400/300"));
        items.add(new FoundItem("משקפי שמש", "חצר", "", "https://picsum.photos/id/1011/400/300"));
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
