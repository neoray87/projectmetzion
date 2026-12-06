package com.example.myapplication;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ListView;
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

import com.example.myapplication.FoundItem;
import com.example.myapplication.ItemRepository;
import com.example.myapplication.R;
import com.example.myapplication.ReportActivity;
import com.google.android.material.navigation.NavigationView;
import com.squareup.picasso.Picasso;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    // הטלפון של מזכירות בית הספר. להחליף במספר אמיתי
    public static final String OFFICE_PHONE = "0501234567";
    private static final String KEY_OPEN_ONLY = "openOnly";

    // מה שמוצג עכשיו. לא תמיד שווה לכל הרשימה: יש סינון "רק מה שלא הוחזר"
    private final ArrayList<FoundItem> shownItems = new ArrayList<>();
    private ArrayAdapter<FoundItem> adapter;
    private DrawerLayout drawerLayout;
    private TextView tvEmpty;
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
        ItemRepository.seedDemoItems();

        // שלב 3, TODO 2: ה-Adapter בונה שורה אחת מכל מציאה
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

                if(item != null)
                {
                    tvTitle.setText(item.getTitle());
                    tvSubtitle.setText(item.getLocation() + " · " + item.getTimeText());
                    tvBadge.setVisibility(item.isReturned() ? View.VISIBLE : View.GONE);
                    showImage(item, ivThumb);
                }

                // אם item לא null:
                //   tvTitle = שם המציאה, tvSubtitle = מקום · שעה (getTimeText)
                //   tvBadge: VISIBLE אם הוחזר, אחרת GONE. חובה בשני המקרים: convertView ממוחזר!
                //   showImage(item, ivThumb)

                return convertView;
            }
        };

        ListView lvItems = findViewById(R.id.lvItems);
        tvEmpty = findViewById(R.id.tvEmpty);
        lvItems.setAdapter(adapter);
        lvItems.setEmptyView(tvEmpty);
        // שלב 3, TODO 4: position הוא מקום ברשימה המוצגת (shownItems), לא ברשימה המלאה
        lvItems.setOnItemClickListener((parent, view, position, id) ->
        {
                showDetails(shownItems.get(position));
        });
        // שלב 3, TODO 7: לחיצה ארוכה מוחקת, אחרי אישור ב-AlertDialog

        lvItems.setOnItemLongClickListener((parent, view, position, id) -> {
            confirmDelete(shownItems.get(position));
            return true;
        });
        initializeMenu();
        refreshList();
    }

    // שלב 3, TODO 3: בונים מחדש את מה שמוצג, לפי הסינון, ומודיעים ל-Adapter
    private void refreshList() {
        shownItems.clear();
        for (FoundItem foundItem : ItemRepository.getAll()) {
            if (!openOnly || !foundItem.isReturned()) {
                shownItems.add(foundItem);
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

    // שלב 3, TODO 5: חלון פרטים עם layout משלנו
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
        btnCall.setEnabled(item.hasPhone());
        btnReturned.setText(item.isReturned() ? "סמן הוחזר לבעלים": "בטל סימון הוחזר " );
        btnNavigate.setOnClickListener(f -> IntentHelper.navigate(this, item.getLocation()));
        btnCall.setOnClickListener(f -> IntentHelper.dial(this, item.getFinderPhone()));
        btnReturned.setOnClickListener(v ->
        {
            item.setReturned(!item.isReturned());
            refreshList();
            dialog.dismiss();
        });
        btnClose.setOnClickListener(vd -> dialog.dismiss());
        dialog.show();
        //   showImage(item, ivBig), ו-tvInfo = שם, מקום ושעה
        //   btnCall.setEnabled(item.hasPhone())  (מקרה קצה: המוצא לא השאיר טלפוןzzzzzz
        //   btnReturned: טקסט לפי isReturned
        //   btnCall -> IntentHelper.dial, btnNavigate -> IntentHelper.navigate
        //   btnReturned -> להפוך את returned, refreshList, dismiss
        //   btnClose -> dismiss
        //   ובסוף: dialog.show()
    }

    // שלב 3, TODO 6: סרגל, המבורגר ופעולות התפריט
    private void initializeMenu() {
                drawerLayout = findViewById(R.id.drawer_layout);
        NavigationView navigationView = findViewById(R.id.nav_view);
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this,
                drawerLayout,
                toolbar,
                R.string.navigation_drawer_open,
                R.string.navigation_drawer_close);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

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

    // שלב 3, TODO 7: מוחקים את המציאה עצמה, לא position. אחרי סינון position כבר מצביע על מציאה אחרת
    private void confirmDelete(FoundItem item) {
        new AlertDialog.Builder(this)
                .setTitle("למחוק את " + item.getTitle() + "?")
                .setMessage("הדיווח יימחק מהרשימה.")
                .setPositiveButton("מחק", (dialog, which) -> {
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
