package com.example.myapplication;

import android.graphics.Bitmap;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

// מציאה אחת. מחלקה רגילה, כמו ב-C#. בכל שלב של הפרויקט היא תקבל עוד שדות
public class FoundItem {

    private String title;
    private String location;
    private String finderPhone;
    private long createdAt;
    private Bitmap photo;   // שלב 2: תמונה מהמצלמה, או null
    private String imageUrl;  // שלב 3: תמונה מהאינטרנט (לדוגמאות), או null
    private boolean returned = false; // שלב 3: הוחזר לבעלים?

    public FoundItem(String title, String location, String finderPhone) {
        this.title = title;
        this.location = location;
        this.finderPhone = finderPhone;
        this.createdAt = System.currentTimeMillis();
    }

    public String getTitle() {
        return title;
    }

    public String getLocation() {
        return location;
    }

    public String getFinderPhone() {
        return finderPhone;
    }

    // שלב 3: מציאה לדוגמה עם תמונה מהאינטרנט
    public FoundItem(String title, String location, String finderPhone, String imageUrl) {
        this(title, location, finderPhone);
        this.imageUrl = imageUrl;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public boolean isReturned() {
        return returned;
    }

    public void setReturned(boolean returned) {
        this.returned = returned;
    }

    public Bitmap getPhoto() {
        return photo;
    }

    public void setPhoto(Bitmap photo) {
        this.photo = photo;
    }

    public boolean hasPhone() {
        return finderPhone != null && !finderPhone.isEmpty();
    }

    public String getTimeText() {
        return new SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(new Date(createdAt));
    }

    // הטקסט שנשלח בשיתוף (Intent מרומז ACTION_SEND)
    public String toShareText() {
        String text = "נמצא: " + title + "\nאיפה: " + location + "\nמתי: " + getTimeText();
        if (hasPhone()) {
            text += "\nטלפון של המוצא: " + finderPhone;
        }
        return text;
    }
}
