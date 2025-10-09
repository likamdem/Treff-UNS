package com.example.treffuns.Activities;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.treffuns.R;
import com.example.treffuns.model.TreffenModel;
import com.example.treffuns.utils.FirebaseUtil;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class NeuTreffenActivity extends AppCompatActivity {
    BottomNavigationView bottomNavigationView;

    private TextInputEditText etMeetingName;
    private AutoCompleteTextView actvCategory;
    private RadioGroup rgMeetingType;
    private RadioButton rbPrivate;
    private RadioButton rbPublic;
    private TextInputEditText etLocation;
    private Button btnEditMeeting;
    private Button btnSaveMeeting;
    private Button btnDeleteMeeting; // NEU: Delete Button

    private List<View> editableFields; // Liste der bearbeitbaren Felder
    private boolean isEditingMode = false;
    private TreffenModel currentMeeting;

    @SuppressLint("MissingInflatedId")

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_neu_treffen);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        bottomNavigationView = findViewById(R.id.bottom_nav);
        bottomNavigationView.setOnItemSelectedListener(this::onNavigationItemSelected);
        etMeetingName = findViewById(R.id.et_meeting_name);
        actvCategory = findViewById(R.id.actv_category);
        rgMeetingType = findViewById(R.id.rg_meeting_type);
        rbPrivate = findViewById(R.id.rb_private);
        rbPublic = findViewById(R.id.rb_public);
        etLocation = findViewById(R.id.et_location);
        btnEditMeeting = findViewById(R.id.btn_edit_meeting);
        btnSaveMeeting = findViewById(R.id.btn_save_meeting);
        btnDeleteMeeting = findViewById(R.id.btn_delete_meeting); // Initialisiere den Löschen-Button

        // Liste der bearbeitbaren Felder
        editableFields = new ArrayList<>();
        editableFields.add(etMeetingName);
        editableFields.add(actvCategory);
        editableFields.add(rgMeetingType); // Die RadioGroup selbst wird disabled/enabled
        editableFields.add(etLocation);

        String[] categories = {"Lernen", "Sport", "Gaming", "Musik", "Kultur", "Diskussion", "Essen", "Sonstiges"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line, // Layout für Dropdown-Items
                categories
        );
        actvCategory.setAdapter(adapter);
        loadMeetingData();
        setFieldsEditable(false);
        btnSaveMeeting.setVisibility(View.GONE);
        btnEditMeeting.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!isEditingMode) {
                    // In den Bearbeitungsmodus wechseln
                    isEditingMode = true;
                    setFieldsEditable(true);
                    btnEditMeeting.setText("Abbrechen");
                    btnSaveMeeting.setVisibility(View.VISIBLE);
                    btnDeleteMeeting.setVisibility(View.GONE);
                } else {
                    // Bearbeitungsmodus abbrechen
                    isEditingMode = false;
                    setFieldsEditable(false);
                    btnEditMeeting.setText("Bearbeiten");
                    btnSaveMeeting.setVisibility(View.GONE);
                    btnDeleteMeeting.setVisibility(View.VISIBLE);
                    // Lade die ursprünglichen Daten neu, falls Bearbeitung abgebrochen wird
                    loadMeetingData();
                }
            }
        });
        btnSaveMeeting.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveMeetingChanges();
            }
        });
        btnDeleteMeeting.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDeleteConfirmationDialog();
            }
        });
    }

    /**
     * Lädt die Meeting-Daten in die UI-Elemente.
     * (Simuliert den Ladevorgang aus einer Datenbank/API)
     */
    private void loadMeetingData() {
       FirebaseUtil.currentUserTreffen()
                .get().addOnCompleteListener(task -> { // <-- Lambda-Ausdruck: task -> { ... }
                    if (task.isSuccessful()) {
                        DocumentSnapshot documentSnapshot = task.getResult(); // Hole das Ergebnis
                        if (documentSnapshot.exists()) {
                            currentMeeting = documentSnapshot.toObject(TreffenModel.class);
                            if (currentMeeting != null) {
                                displayMeetingData(currentMeeting);
                                // Optional: Nur der Ersteller kann bearbeiten/löschen
                                checkCreatorPermissions();
                            }
                        } else {
                            Toast.makeText(NeuTreffenActivity.this, "Meeting nicht gefunden.", Toast.LENGTH_SHORT).show();
                            finish(); // Activity schließen, wenn Meeting nicht existiert
                        }
                    } else { // Der Task ist fehlgeschlagen
                        Toast.makeText(NeuTreffenActivity.this, "Fehler beim Laden der Daten: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                        finish();
                    }
                });
    }

    /**
     * Zeigt die Meeting-Daten in den UI-Elementen an.
     * @param meeting Das Meeting-Objekt.
     */
    private void displayMeetingData(TreffenModel meeting) {
        etMeetingName.setText(meeting.getTreffenName());
        actvCategory.setText(meeting.getKategorie(), false); // false, um kein Dropdown zu öffnen
        etLocation.setText(meeting.getLocation());

        if (meeting.getTreffenType() != null && meeting.getTreffenName().equals("Present")) {
            rbPrivate.setChecked(true);
        } else {
            rbPublic.setChecked(true);
        }
    }


    /**
     * Überprüft, ob der aktuelle Benutzer der Ersteller des Meetings ist,
     * um Bearbeitungs-/Löschberechtigungen zu steuern. (Optional)
     */
    private void checkCreatorPermissions() {
        if ( currentMeeting != null && FirebaseUtil.currentUserId().equals(currentMeeting.getUserId())) {
            // Benutzer ist der Ersteller, Buttons sind sichtbar
            btnEditMeeting.setVisibility(View.VISIBLE);
            btnDeleteMeeting.setVisibility(View.VISIBLE);
        } else {
            // Benutzer ist nicht der Ersteller, Buttons ausblenden
            btnEditMeeting.setVisibility(View.GONE);
            btnDeleteMeeting.setVisibility(View.GONE);
            Toast.makeText(this, "Sie sind nicht der Ersteller dieses Meetings.", Toast.LENGTH_LONG).show();
        }
    }

    private void setFieldsEditable(boolean editable) {
        for (View view : editableFields) {
            view.setEnabled(editable);
            view.setFocusable(editable);
            view.setFocusableInTouchMode(editable);

            if (view instanceof EditText) {
                if (!editable) {
                    ((EditText) view).clearFocus();
                }
            } else if (view instanceof RadioGroup) {
                ((RadioGroup) view).setEnabled(editable);
                for (int i = 0; i < ((RadioGroup) view).getChildCount(); i++) {
                    View radioButton = ((RadioGroup) view).getChildAt(i);
                    if (radioButton instanceof RadioButton) {
                        radioButton.setEnabled(editable);
                    }
                }
            }
        }

        if (!editable) {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null && getCurrentFocus() != null) {
                imm.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);
            }
        }
    }

    private void saveMeetingChanges() {
        String newMeetingName = etMeetingName.getText().toString().trim();
        String newCategory = actvCategory.getText().toString().trim();
        String newLocation = etLocation.getText().toString().trim();

        int selectedTypeId = rgMeetingType.getCheckedRadioButtonId();
        String newMeetingType;
        if (selectedTypeId == R.id.rb_private) {
            newMeetingType = "Present";
        } else {
            newMeetingType = "Online";
        }

        if (newMeetingName.isEmpty() || newCategory.isEmpty() || newLocation.isEmpty()) {
            Toast.makeText(this, "Bitte füllen Sie alle Felder aus.", Toast.LENGTH_SHORT).show();
            return;
        }

        currentMeeting.setTreffenName(newMeetingName);
        currentMeeting.setKategorie(newCategory);
        currentMeeting.setTreffenType(newMeetingType);
        currentMeeting.setLocation(newLocation);

        FirebaseUtil.currentUserTreffen()
                .set(currentMeeting)
                .addOnCompleteListener(task -> { // <-- Lambda-Ausdruck: task -> { ... }
                    if (task.isSuccessful()) {
                        Toast.makeText(NeuTreffenActivity.this, "Änderungen gespeichert!", Toast.LENGTH_SHORT).show();
                        isEditingMode = false;
                        setFieldsEditable(false);
                        btnEditMeeting.setText("Bearbeiten");
                        btnSaveMeeting.setVisibility(View.GONE);
                        btnDeleteMeeting.setVisibility(View.VISIBLE);
                    } else {
                        Toast.makeText(NeuTreffenActivity.this, "Fehler beim Speichern: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void showDeleteConfirmationDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Meeting löschen")
                .setMessage("Sind Sie sicher, dass Sie dieses Meeting löschen möchten? Diese Aktion kann nicht rückgängig gemacht werden.")
                .setPositiveButton("Löschen", (dialog, which) -> deleteMeeting()) // Lambda für DialogInterface.OnClickListener
                .setNegativeButton("Abbrechen", null)
                .show();
    }

    /**
     * Löscht das Meeting aus Firestore.
     * Verwendet OnCompleteListener mit Lambda-Ausdruck.
     */
    private void deleteMeeting() {
        FirebaseUtil.currentUserTreffen()
                .delete()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(NeuTreffenActivity.this, "Meeting erfolgreich gelöscht!", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        Toast.makeText(NeuTreffenActivity.this, "Fehler beim Löschen: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private boolean onNavigationItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.nav_home) {
            navigateToFragment(HomeActivity.FRAGMENT_HOME);
        } else if (item.getItemId() == R.id.nav_suche) {
            navigateToFragment(HomeActivity.FRAGMENT_SEARCH);
        } else if (item.getItemId() == R.id.nav_neues) {
            navigateToFragment(HomeActivity.FRAGMENT_ADD);
        }else
        {
            navigateToFragment(HomeActivity.FRAGMENT_PROFILE);
        }
        return true;
    }

    private void navigateToFragment(int id){

        Intent intent = new Intent(NeuTreffenActivity.this, HomeActivity.class);
        // Fragment-Code als Extra hinzufügen
        intent.putExtra(HomeActivity.EXTRA_FRAGMENT_TO_SHOW, id);
        // Optional: Alte Activities im Stack löschen, damit HomeActivity die einzige ist
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }
}
