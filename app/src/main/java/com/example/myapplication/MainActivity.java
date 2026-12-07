package com.example.myapplication;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.IntentCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.navigation.NavigationView;
import com.squareup.picasso.Picasso;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    // הטלפון של מזכירות בית הספר. להחליף במספר אמיתי
    public static final String OFFICE_PHONE = "0501234567";
    private static final String KEY_OPEN_ONLY = "openOnly";
    private static final long REFRESH_MS = 60 * 1000;

    // מה שמוצג עכשיו. לא תמיד שווה לכל הרשימה: יש סינון "רק מה שלא הוחזר"
    private final ArrayList<FoundItem> shownItems = new ArrayList<>();
    private ArrayAdapter<FoundItem> adapter;
    private DrawerLayout drawerLayout;
    private TextView tvEmpty;
    private ProgressBar progressLoad;

    // שלב 4: Handler של ה-UI Thread, ו-Runnable שמרענן את הרשימה ומכניס את עצמו שוב לתור
    private final Handler handler = new Handler(Looper.getMainLooper());
    // שלב 4, TODO 4: כל דקה "לפני X דק'" מתעדכן, בלי שהמשתמש עושה כלום
    private final Runnable refreshTicker = new Runnable() {
        @Override
        public void run() {
            adapter.notifyDataSetChanged();
            handler.postDelayed(this, REFRESH_MS);
            Toast.makeText(MainActivity.this, "רענון", Toast.LENGTH_SHORT).show();
        }
    };
    private boolean openOnly = false;

    // Intent מפורש + תוצאה (שלבים 1–2). מסך הדיווח מחזיר את פרטי המציאה והתמונה
    private final ActivityResultLauncher<Intent> reportLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Intent data = result.getData();
                    FoundItem item = new FoundItem(
                            data.getStringExtra(ReportActivity.EXTRA_TITLE),
                            data.getStringExtra(ReportActivity.EXTRA_LOCATION),
                            data.getStringExtra(ReportActivity.EXTRA_PHONE));
                    Bitmap photo = IntentCompat.getParcelableExtra(data, ReportActivity.EXTRA_PHOTO, Bitmap.class);
                    item.setPhoto(photo);
                    ItemRepository.add(item);
                    refreshList();
                    Toast.makeText(this, "הדיווח נוסף", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        // כמו בתבנית של Android Studio: שהסרגל העליון לא יוסתר מתחת לשורת הסטטוס
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.drawer_layout), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        if (savedInstanceState != null) {
            openOnly = savedInstanceState.getBoolean(KEY_OPEN_ONLY);
        }

        // שלב 3: ה-Adapter בונה שורה אחת מכל מציאה
        adapter = new ArrayAdapter<FoundItem>(this, 0, shownItems) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                if (convertView == null) {
                    convertView = LayoutInflater.from(getContext()).inflate(R.layout.item_found, parent, false);
                }
                FoundItem item = getItem(position);
                ImageView ivThumb = convertView.findViewById(R.id.ivThumb);
                TextView tvTitle = convertView.findViewById(R.id.tvTitle);
                TextView tvSubtitle = convertView.findViewById(R.id.tvSubtitle);
                TextView tvBadge = convertView.findViewById(R.id.tvBadge);

                if (item != null) {
                    tvTitle.setText(item.getTitle());
                    // שלב 4, TODO 1ב: הזמן היחסי במקום השעה
                    tvSubtitle.setText(item.getTitle() +" - " + item.getLocation() + " · " + item.getAgeText());
                    // convertView ממוחזר: חייבים לקבוע את הבאדג' בשני המקרים, אחרת הוא "נדבק" לשורה אחרת
                    tvBadge.setVisibility(item.isReturned() ? View.VISIBLE : View.GONE);
                    showImage(item, ivThumb);
                }
                return convertView;
            }
        };

        ListView lvItems = findViewById(R.id.lvItems);
        tvEmpty = findViewById(R.id.tvEmpty);
        lvItems.setAdapter(adapter);
        lvItems.setEmptyView(tvEmpty);

        // שלב 3: position הוא מקום ברשימה המוצגת (shownItems), לא ברשימה המלאה
        lvItems.setOnItemClickListener((parent, view, position, id) -> showDetails(shownItems.get(position)));

        // שלב 3: לחיצה ארוכה מוחקת, אחרי אישור ב-AlertDialog
        lvItems.setOnItemLongClickListener((parent, view, position, id) -> {
            confirmDelete(shownItems.get(position));
            return true;
        });

        initializeMenu();
        refreshList();

        progressLoad = findViewById(R.id.progressLoad);
        if (!ItemRepository.isLoaded()) {
            progressLoad.setVisibility(View.VISIBLE);
            tvEmpty.setText("טוען מציאות…");
        }

        ItemRepository.loadDemoItems(() -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            progressLoad.setVisibility(View.GONE);
            refreshList();
        });
        // קוראים ל-ItemRepository.loadDemoItems עם lambda. בתוכה: אם isFinishing או isDestroyed – יוצאים.
        // אחרת: מסתירים את progressLoad וקוראים ל-refreshList
    }

    // שלב 4, TODO 5: מתחילים לרענן כשהמסך גלוי, ועוצרים כשהוא מוסתר
    @Override
    protected void onResume() {
        super.onResume();
        handler.removeCallbacks(refreshTicker);
        handler.postDelayed(refreshTicker, REFRESH_MS);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(refreshTicker);
    }

    // שלב 3: בונים מחדש את מה שמוצג, לפי הסינון, ומודיעים ל-Adapter
    private void refreshList() {
        shownItems.clear();
        for (FoundItem item : ItemRepository.getAll()) {
            if (!openOnly || !item.isReturned()) {
                shownItems.add(item);
            }
        }
        adapter.notifyDataSetChanged();
        tvEmpty.setText(openOnly ? "כל המציאות הוחזרו לבעלים" : "עוד אין דיווחים. פתחו את התפריט ודווחו");
    }

    // תמונה מהמצלמה (Bitmap) או מהאינטרנט (Picasso). מקרה קצה: כתובת ריקה מקריסה את Picasso
    private void showImage(FoundItem item, ImageView target) {
        if (item.getPhoto() != null) {
            target.setImageBitmap(item.getPhoto());
        } else if (item.getImageUrl() != null && !item.getImageUrl().isEmpty()) {
            Picasso.get()
                    .load(item.getImageUrl())
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_dialog_alert)
                    .into(target);
        } else {
            target.setImageResource(android.R.drawable.ic_menu_camera);
        }
    }

    // שלב 3: חלון פרטים עם layout משלנו
    private void showDetails(FoundItem item) {
        Dialog dialog = new Dialog(this);
        dialog.setContentView(R.layout.dialog_item_details);

        ImageView ivBig = dialog.findViewById(R.id.ivBig);
        TextView tvInfo = dialog.findViewById(R.id.tvInfo);
        Button btnCall = dialog.findViewById(R.id.btnCall);
        Button btnNavigate = dialog.findViewById(R.id.btnNavigate);
        Button btnReturned = dialog.findViewById(R.id.btnReturned);
        Button btnClose = dialog.findViewById(R.id.btnClose);

        showImage(item, ivBig);
        tvInfo.setText(item.getTitle() + "\n" + item.getLocation() + " · " + item.getTimeText());
        // מקרה קצה: המוצא לא השאיר טלפון
        btnCall.setEnabled(item.hasPhone());
        btnReturned.setText(item.isReturned() ? "בטל סימון הוחזר" : "סמן שהוחזר לבעלים");

        btnCall.setOnClickListener(v -> IntentHelper.dial(this, item.getFinderPhone()));
        btnNavigate.setOnClickListener(v -> IntentHelper.navigate(this, item.getLocation()));
        btnReturned.setOnClickListener(v -> {
            item.setReturned(!item.isReturned());
            refreshList();
            dialog.dismiss();
        });
        btnClose.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    // שלב 3: סרגל, המבורגר ופעולות התפריט
    private void initializeMenu() {
        drawerLayout = findViewById(R.id.drawer_layout);
        NavigationView navigationView = findViewById(R.id.nav_view);
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawerLayout, toolbar, R.string.navigation_drawer_open, R.string.navigation_drawer_close);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        // אחרי סיבוב מסך: שהסימון בתפריט יתאים למצב הסינון
        navigationView.getMenu().findItem(R.id.menu_open_only).setChecked(openOnly);

        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.menu_report) {
                reportLauncher.launch(new Intent(this, ReportActivity.class));
            } else if (id == R.id.menu_open_only) {
                openOnly = !openOnly;
                item.setChecked(openOnly);
                refreshList();
            } else if (id == R.id.menu_share) {
                shareSummary();
            } else if (id == R.id.menu_call_office) {
                IntentHelper.dial(this, OFFICE_PHONE);
            } else if (id == R.id.menu_about) {
                new AlertDialog.Builder(this)
                        .setTitle("מציאון")
                        .setMessage("פתוחות: " + ItemRepository.countOpen() + " מתוך " + ItemRepository.size())
                        .setPositiveButton("סגור", null)
                        .show();
            }
            drawerLayout.closeDrawer(GravityCompat.START);
            return true;
        });
    }

    private void shareSummary() {
        FoundItem latest = ItemRepository.getLatest();
        if (latest == null) {
            Toast.makeText(this, "אין מה לשתף", Toast.LENGTH_SHORT).show();
            return;
        }
        IntentHelper.share(this, latest.toShareText());
    }

    // שלב 3: מוחקים את המציאה עצמה, לא position. אחרי סינון position כבר מצביע על מציאה אחרת
    private void confirmDelete(FoundItem item) {
        new AlertDialog.Builder(this)
                .setTitle("למחוק את " + item.getTitle() + "?")
                .setMessage("אי אפשר לבטל את המחיקה")
                .setPositiveButton("מחק", (d, which) -> {
                    ItemRepository.remove(item);
                    refreshList();
                })
                .setNegativeButton("ביטול", null)
                .show();
    }

    // הרשימה עצמה שורדת סיבוב כי היא ב-ItemRepository. צריך לשמור רק את מצב הסינון
    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(KEY_OPEN_ONLY, openOnly);
    }
}
