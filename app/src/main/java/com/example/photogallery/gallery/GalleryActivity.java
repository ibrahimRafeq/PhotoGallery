package com.example.photogallery.gallery;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;

import com.example.photogallery.auth.AuthManager;
import com.example.photogallery.databinding.ActivityGalleryBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.squareup.picasso.Picasso;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class GalleryActivity extends AppCompatActivity {

    ActivityGalleryBinding binding;
    Bitmap bitmap;

    String userId;

    FirebaseAuth auth = FirebaseAuth.getInstance();
    FirebaseFirestore firestore = FirebaseFirestore.getInstance();

    List<String> imageList = new ArrayList<>();
    PhotoAdapter adapter;
    AuthManager authManager = new AuthManager(GalleryActivity.this);

    ActivityResultLauncher<Intent> launcher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {

                if (result.getResultCode() == RESULT_OK && result.getData() != null) {

                    Bundle extras = result.getData().getExtras();
                    if (extras == null) {
                        Toast.makeText(this, "فشل التقاط الصورة", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    bitmap = (Bitmap) extras.get("data");

                    if (bitmap == null) {
                        Toast.makeText(this, "لا يمكن قراءة الصورة", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    String fileName = userId + "_" + System.currentTimeMillis() + ".jpg";


                    try {
                        authManager.uploadImage(bitmap, fileName, "background/", new AuthManager.OnImageUploadCallback() {
                            @Override
                            public void onSuccess(String imageUrl) {

                                saveImageToFirestore(imageUrl);
                                Toast.makeText(GalleryActivity.this, "تم رفع الصورة", Toast.LENGTH_SHORT).show();
                            }

                            @Override
                            public void onFailure(String error) {
                                Toast.makeText(GalleryActivity.this, "خطأ: " + error, Toast.LENGTH_SHORT).show();
                            }
                        });
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
            }
    );

    ActivityResultLauncher<String> galleryLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {

                if (uri != null) {
                    try {
                        Bitmap bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), uri);

                        String fileName = userId + "_" + System.currentTimeMillis() + ".jpg";

                        authManager.uploadImage(bitmap, fileName, "background/", new AuthManager.OnImageUploadCallback() {
                            @Override
                            public void onSuccess(String imageUrl) {
                                saveImageToFirestore(imageUrl);
                                Toast.makeText(GalleryActivity.this, "Upload Photo", Toast.LENGTH_SHORT).show();
                            }

                            @Override
                            public void onFailure(String error) {
                                Toast.makeText(GalleryActivity.this, "error" + error, Toast.LENGTH_SHORT).show();
                            }
                        });

                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
            });


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityGalleryBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        userId = auth.getCurrentUser().getUid();
        String url = getIntent().getStringExtra("imageUrl");
        Picasso.get().load(url).into(binding.imgProfile3);


        binding.addPhoto.setOnClickListener(v -> {
            showPhotoOptions();
        });


        setupRecycler();
        loadImages();
    }

    private void setupRecycler() {
        binding.rvPhotos.setLayoutManager(new GridLayoutManager(GalleryActivity.this, 2));
        adapter = new PhotoAdapter(this, imageList);
        binding.rvPhotos.setAdapter(adapter);
    }

    private void showPhotoOptions() {
        String[] options = {"Take A Picture", "Choose An Image From The Gallery"};

        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Choose How To Add The Image")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
                        launcher.launch(intent);
                    } else {
                        galleryLauncher.launch("image/*");
                    }
                })
                .show();
    }

    private void loadImages() {
        firestore.collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {

                    List<String> urls = (List<String>) documentSnapshot.get("backgroundImages");

                    if (urls != null) {
                        imageList.clear();
                        imageList.addAll(urls);
                        adapter.notifyDataSetChanged();
                    }
                });
    }

    private void saveImageToFirestore(String url) {
        firestore.collection("users")
                .document(userId)
                .update("backgroundImages", FieldValue.arrayUnion(url))
                .addOnSuccessListener(unused -> {

                    imageList.add(url);
                    adapter.notifyItemInserted(imageList.size() - 1);

                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Firestore Error: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
    }
}
