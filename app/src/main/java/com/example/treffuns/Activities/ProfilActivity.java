package com.example.treffuns.Activities;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.treffuns.R;
import com.example.treffuns.model.UserModel;
import com.example.treffuns.utils.FirebaseUtil;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class ProfilActivity extends AppCompatActivity {
    BottomNavigationView bottomNavigationView;


    private EditText etVorname;
    private EditText etNachname;
    private EditText etStudiengang;
    private EditText etSemester;
    private EditText etCampus;
    private EditText etPseudo;
    private Button btnChangeProfile;


    private boolean isEditingMode = false;
    private List<EditText> editableFields;

    UserModel userModel;


    @SuppressLint("MissingInflatedId")

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_profil);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        etPseudo = findViewById(R.id.et_pseudo);
        etVorname = findViewById(R.id.et_vorname);
        etNachname = findViewById(R.id.et_nachname);
        etStudiengang = findViewById(R.id.et_studiengang);
        etSemester = findViewById(R.id.et_semester);
        etCampus = findViewById(R.id.et_campus);
        btnChangeProfile = findViewById(R.id.btn_change_profile);
        editableFields = new ArrayList<>();
        editableFields.add(etVorname);
        editableFields.add(etNachname);
        editableFields.add(etStudiengang);
        editableFields.add(etSemester);
        editableFields.add(etCampus);
        editableFields.add(etPseudo);

        // Setze den initialen Zustand der Felder (nicht bearbeitbar)
        setFieldsEditable(false);
        getUserDetail();
        btnChangeProfile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Umschalten des Bearbeitungsmodus
                isEditingMode = !isEditingMode;
                setFieldsEditable(isEditingMode); // Aktualisiere den Zustand der Felder

                // Passe den Button-Text an den aktuellen Modus an
                if (isEditingMode) {
                    btnChangeProfile.setText("Speichern"); // Oder "Änderungen speichern"
                } else {
                    btnChangeProfile.setText("Profil bearbeiten");
                    setUserDetail();
                }
            }
        });

        bottomNavigationView = findViewById(R.id.bottom_nav);
        if (bottomNavigationView != null){
            bottomNavigationView.setOnItemSelectedListener(this::onNavigationItemSelected);
            bottomNavigationView.setSelectedItemId(R.id.aende_profile);
        }
    }


    void setUserDetail(){
        String pseudo = etPseudo.getText().toString();
        String vorname = etVorname.getText().toString();
        String nachname = etNachname.getText().toString();
        String studiengang = etStudiengang.getText().toString();
        int semester = 0;
        try {
            semester  = Integer.parseInt(etSemester.getText().toString());;
        }catch (Exception e){
            etSemester.setError("Semester ist ein Zahl kleiner 15.");
        }
        String campus = etCampus.getText().toString();

        if (pseudo.isBlank() || pseudo.length() < 5){
            etPseudo.setError("Pseudo muss mindesten 5 Zeichen beinhalten.");
            return;
        }
        if (semester >=15 || semester == 0){
            etSemester.setError("Semester ist ein Zahl zwischen 1 und 15.");
        }
        if (userModel!= null){
            userModel.setPseudo(pseudo);
            userModel.setVorname(vorname);
            userModel.setNachname(nachname);
            userModel.setStudiengang(studiengang);
            userModel.setSemester(semester);
            userModel.setCampus(campus);
        }
        FirebaseUtil.currentUserDetails().set(userModel).addOnCompleteListener(new OnCompleteListener<Void>() {
            @Override
            public void onComplete(@NonNull Task<Void> task) {
                if (task.isSuccessful()){
                    startActivity(new Intent(ProfilActivity.this, HomeActivity.class));
                }
            }
        });
    }

    void getUserDetail(){
        FirebaseUtil.currentUserDetails().get().addOnCompleteListener(new OnCompleteListener<DocumentSnapshot>() {
            @Override
            public void onComplete(@NonNull Task<DocumentSnapshot> task) {
                if (task.isSuccessful()){
                    userModel = task.getResult().toObject(UserModel.class);
                    if (userModel != null){
                        etPseudo.setText(userModel.getPseudo());
                        etVorname.setText(userModel.getVorname());
                        etNachname.setText(userModel.getNachname());
                        etStudiengang.setText(userModel.getStudiengang());
                        if (userModel.getSemester() == -1){
                            etSemester.setText( "");
                        }else{
                            etSemester.setText(String.valueOf(userModel.getSemester()));
                        }
                        etCampus.setText(userModel.getCampus());
                    }
                }
            }
        });
    }

    private void setFieldsEditable(boolean editable) {
        for (EditText field : editableFields) {
            field.setEnabled(editable);
            field.setFocusable(editable);
            field.setFocusableInTouchMode(editable);

            // Wenn das Feld nicht mehr bearbeitbar ist, entferne den Fokus
            if (!editable) {
                field.clearFocus();
            }
        }

        // Optional: Tastatur verstecken, wenn der Bearbeitungsmodus beendet wird
        if (!editable) {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE); // Für Activity
            // InputMethodManager imm = (InputMethodManager) requireContext().getSystemService(Context.INPUT_METHOD_SERVICE); // Für Fragment
            if (imm != null && getCurrentFocus() != null) {
                imm.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0); // Für Activity
                // imm.hideSoftInputFromWindow(getView().getWindowToken(), 0); // Für Fragment, wenn im RootView
            }
        }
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

        Intent intent = new Intent(ProfilActivity.this, HomeActivity.class);
        // Fragment-Code als Extra hinzufügen
        intent.putExtra(HomeActivity.EXTRA_FRAGMENT_TO_SHOW, id);
        // Optional: Alte Activities im Stack löschen, damit HomeActivity die einzige ist
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

}
