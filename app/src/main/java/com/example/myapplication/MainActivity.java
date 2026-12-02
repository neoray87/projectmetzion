package com.example.myapplication;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    // הטלפון של מזכירות בית הספר. להחליף במספר אמיתי
    public static final String OFFICE_PHONE = "0501234567";

    private TextView tvCount;
    private TextView tvLatest;
    private Button btnNavigate;
    private ImageView ivLatest;
    private Button btnShare;

    // TODO 3: Intent מפורש + תוצאה. מסך הדיווח מחזיר את פרטי המציאה
    private final ActivityResultLauncher<Intent> reportLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Intent data = result.getData();
                    String title = data.getStringExtra(ReportActivity.EXTRA_TITLE);
                    String location = data.getStringExtra(ReportActivity.EXTRA_LOCATION);
                    String phone = data.getStringExtra(ReportActivity.EXTRA_PHONE);
                    FoundItem item = new FoundItem(title, location, phone);
                    item.setPhoto(data.getParcelableExtra(ReportActivity.EXTRA_PHOTO));
                    ItemRepository.add(item);
                    refresh();
                    Toast.makeText(this, "הדיווח נוסף", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "הדיווח בוטל", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvCount = findViewById(R.id.tvCount);
        tvLatest = findViewById(R.id.tvLatest);
        btnNavigate = findViewById(R.id.btnNavigate);
        btnShare = findViewById(R.id.btnShare);
        Button btnReport = findViewById(R.id.btnReport);
        Button btnCallOffice = findViewById(R.id.btnCallOffice);
        ivLatest = findViewById(R.id.ivLatest);
        btnCallOffice.setOnClickListener(v -> IntentHelper.dial(this, OFFICE_PHONE));
        btnNavigate.setOnClickListener(v -> {
            FoundItem latest = ItemRepository.getLatest();
            if (latest != null) {
                IntentHelper.navigate(this, latest.getLocation());
            }
        });
        btnShare.setOnClickListener(v -> {
            FoundItem latest = ItemRepository.getLatest();
            if (latest != null) {
                IntentHelper.share(this, latest.toShareText());
            }
        });


        // TODO 4: btnReport פותח את ReportActivity דרך reportLauncher.launch(new Intent(this, ReportActivity.class))

        // TODO 5: שלושה Intents מרומזים, דרך IntentHelper
        //   btnCallOffice -> IntentHelper.dial עם OFFICE_PHONE
        //   btnNavigate -> IntentHelper.navigate עם המקום של ItemRepository.getLatest() (לבדוק שלא null)
        //   btnShare -> IntentHelper.share עם toShareText של האחרונה (לבדוק שלא null)

        refresh();
        btnReport.setOnClickListener(v -> {
            reportLauncher.launch(new Intent(this, ReportActivity.class));
        });
    }



    // TODO 6: מציגים את המצב הנוכחי. מקרה קצה: עוד אין דיווחים
    private void refresh() {
        FoundItem latest = ItemRepository.getLatest();
        tvCount.setText("דווחו " + ItemRepository.size() +" "+ "אבידות");
        if (latest == null)
        {
            tvLatest.setText("עוד לא דווחו מציאות. היה הראשון לדווח!");
            btnNavigate.setEnabled(false);
            btnShare.setEnabled(false);
            return;
        }

        ivLatest.setImageBitmap(latest.getPhoto());
        ivLatest.setVisibility(View.VISIBLE);
        String details = latest.getTitle() + " • " + latest.getLocation() + " (" + latest.getTimeText() + ")";
        tvLatest.setText(details);
        btnNavigate.setEnabled(true);
        btnShare.setEnabled(true);
        if(latest.getPhoto() == null)
        {
            ivLatest.setImageResource(android.R.drawable.ic_menu_gallery);
        }
    }
}
