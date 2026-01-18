package com.example.photogallery.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.photogallery.databinding.ActivityLoginBinding;
import com.example.photogallery.gallery.GalleryActivity;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.List;

public class LoginActivity extends AppCompatActivity {

    ActivityLoginBinding binding;
    private AuthManager authManager;
    String userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        authManager = new AuthManager(LoginActivity.this);

        binding.btnLogin.setOnClickListener(view -> loginUser());
        binding.createAnAccount.setOnClickListener(v ->
                startActivity(new Intent(LoginActivity.this, SignUpActivity.class))
        );
    }

    private void loginUser() {

        String email = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
            Toast.makeText(this, "error on input", Toast.LENGTH_SHORT).show();
            return;
        }

        binding.btnLogin.setEnabled(false);

        authManager.Login(email, password, new OnCompleteListener<AuthResult>() {
            @Override
            public void onComplete(@NonNull Task<AuthResult> task) {

                if (task.isSuccessful()) {

                    userId = task.getResult().getUser().getUid();

                    authManager.fetchUserData(userId, new OnCompleteListener<DocumentSnapshot>() {
                        @Override
                        public void onComplete(@NonNull Task<DocumentSnapshot> task) {

                            binding.btnLogin.setEnabled(true);

                            if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {

                                DocumentSnapshot doc = task.getResult();
                                String name = doc.getString("name");
                                List<String> images = (List<String>) doc.get("imageUrl");
                                String imageUrl = (images != null && !images.isEmpty()) ? images.get(0) : "";

                                Intent intent = new Intent(LoginActivity.this, GalleryActivity.class);

                                intent.putExtra("name", name != null ? name : "");
                                intent.putExtra("imageUrl", imageUrl != null ? imageUrl : "");
                                intent.putExtra("userId", userId);

                                startActivity(intent);
                                finish();

                            } else {
                                Toast.makeText(LoginActivity.this, "not found information user", Toast.LENGTH_SHORT).show();
                            }
                        }
                    });

                } else {
//                    binding.progress.setVisibility(View.GONE);
                    binding.btnLogin.setEnabled(true);
                    Toast.makeText(LoginActivity.this, "error on login", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }
}
