package com.example.photogallery.auth;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.photogallery.databinding.ActivitySignUpBinding;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;

import java.io.IOException;

public class SignUpActivity extends AppCompatActivity {

    ActivitySignUpBinding binding;
    private FirebaseAuth auth;
    private Bitmap bitmap;
    private String uId;
    private AuthManager authManager;

    ActivityResultLauncher<Intent> launcher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), new ActivityResultCallback<ActivityResult>() {
        @Override
        public void onActivityResult(ActivityResult o) {
            if (o.getResultCode() == RESULT_OK && o.getData() != null) {
                bitmap = (Bitmap) o.getData().getExtras().get("data");
                binding.imgProfile1.setImageBitmap(bitmap);
            }
        }
    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySignUpBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        auth = FirebaseAuth.getInstance();
        authManager = new AuthManager(SignUpActivity.this);

        binding.btnSingUp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {

                String name = binding.etName.getText().toString().trim();
                String email = binding.etEmailAddress.getText().toString().trim();
                String password = binding.etPassword.getText().toString().trim();

                if (name != null && email != null && password != null && bitmap != null) {
                    authManager.register(email, password, new OnCompleteListener<AuthResult>() {
                        @Override
                        public void onComplete(@NonNull Task<AuthResult> task) {
                            if (task.isSuccessful()) {
                                uId = auth.getCurrentUser().getUid();
                                String fileName = uId + "_" + System.currentTimeMillis() + ".jpg";
                                try {
                                    authManager.uploadImage(bitmap, fileName, "profile/", new AuthManager.OnImageUploadCallback() {
                                        @Override
                                        public void onSuccess(String imageUrl) {
                                            authManager.saveUserData(uId, name, email, imageUrl);
                                            startActivity(new Intent(SignUpActivity.this, LoginActivity.class));
                                        }

                                        @Override
                                        public void onFailure(String error) {
                                            Toast.makeText(SignUpActivity.this, "error" + error, Toast.LENGTH_SHORT).show();
                                        }
                                    });

                                } catch (IOException e) {
                                    throw new RuntimeException(e);
                                }
                            }
                        }
                    });
                }else {
                    Toast.makeText(SignUpActivity.this, "error on input", Toast.LENGTH_SHORT).show();
                }

            }
        });

        binding.imgProfile1.setOnClickListener(v -> {
            Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            launcher.launch(intent);
        });

        binding.haveAnAccount.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(SignUpActivity.this, LoginActivity.class));
            }
        });

    }

}
