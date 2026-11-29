package com.white_vault.app;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.card.MaterialCardView;
import com.white_vault.app.data_base.DataBase;
import com.white_vault.app.data_base.DataBaseOperator;
import com.white_vault.app.data_base.Document;
import com.white_vault.app.data_base.Image;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ImagesFragment extends Fragment {

    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();
    Context context;
    LinearLayout image_container;
    ImageButton add_button;
    DataBase db = DataBaseOperator.getDatabase();
    private ActivityResultLauncher<String[]> filePicker;
    private String pendingFilename;
    private String pendingIdentifier;
    Cryptographic cryptographic = new Cryptographic();

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_images, container, false);

        image_container = view.findViewById(R.id.image_container);
        add_button = view.findViewById(R.id.add_image);

        context = getContext();

        loadImages();

        add_button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_add_image, null);

                EditText NewFileName = dialogView.findViewById(R.id.new_file_name);

                TextView title = new TextView(requireContext());
                title.setText("Add New Image");
                title.setTextSize(20);
                title.setPadding(50, 40, 30, 20);

                AlertDialog dialog = new AlertDialog.Builder(context)
                        .setCustomTitle(title)
                        .setView(dialogView)
                        .setPositiveButton("Choose File", (dialogInterface, which) -> {

                            pendingIdentifier = generateIdentifier();
                            pendingFilename = NewFileName.getText().toString().trim();

                            filePicker.launch(new String[]{"image/*"});

                        }).setNegativeButton("Cancel", null).create();

                dialog.show();

                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Color.parseColor("#80fe80"));
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(Color.parseColor("#ff746c"));
            }
        });

        filePicker = registerForActivityResult(new ActivityResultContracts.OpenDocument(),
                uri -> {
                    if (uri != null) {
                        encodeAndSaveFile(uri);
                    }
                }
        );

        return view;
    }

    private void loadImages(){
        databaseExecutor.execute(() -> {
            List<Image> images = db.imageDao().getAllImages();
            requireActivity().runOnUiThread(() -> {
                image_container.removeAllViews();

                for (Image image : images) {
                    addCard(
                            image_container,
                            R.drawable.icon_image,
                            image.identifier,
                            image.name,
                            image.date
                    );
                }
            });
        });
    }

    public void addCard(LinearLayout container, int iconResId, String identifier, String file_name, String date) {

        View cardView = LayoutInflater.from(context).inflate(R.layout.item_image, container, false);
        MaterialCardView card = cardView.findViewById(R.id.image_card);

        ImageView icon = cardView.findViewById(R.id.image_icon);
        TextView nameView = cardView.findViewById(R.id.image_name);
        TextView dateView = cardView.findViewById(R.id.image_date);

        icon.setImageResource(iconResId);
        nameView.setText(file_name);
        dateView.setText(date);

        card.setOnClickListener(v -> {
            fetchImageDetails(identifier);
        });

        container.addView(cardView);
    }

    private void fetchImageDetails(String identifier) {

        databaseExecutor.execute(() -> {
            Image image = db.imageDao().getImage(identifier);
            requireActivity().runOnUiThread(() -> {
                if (image != null) {
                    showImageDetails(image);
                }
            });
        });
    }

    private void showImageDetails(Image image){

        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_show_image, null);

        TextView nameView = dialogView.findViewById(R.id.nameView);
        TextView dateView = dialogView.findViewById(R.id.dateView);

        nameView.setText("File Name :" + image.name);
        dateView.setText("Date :" + image.date);

        TextView title = new TextView(requireContext());
        title.setText("Image Details");
        title.setTextSize(20);
        title.setPadding(50, 40, 30, 20);

        AlertDialog dialog =  new AlertDialog.Builder(context)
                .setCustomTitle(title)
                .setView(dialogView)
                .setPositiveButton("Open", (dialogInterface, which) -> {
                    Intent intent = new Intent(context, ImageViewActivity.class);
                    intent.putExtra("id", image.identifier);
                    startActivity(intent);
                })
                .setNegativeButton("Delete", (dialogInterface, which) -> {

                    new AlertDialog.Builder(context)
                            .setTitle("Delete Image")
                            .setMessage("Are you sure you want to delete context image ?")
                            .setPositiveButton("Delete", (d, w) -> {
                                deleteImage(image.identifier);
                            })
                            .setNegativeButton("Cancel", null).show();
                }).create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Color.parseColor("#80ef80"));
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(Color.parseColor("#ff746c"));

    }

    private void encodeAndSaveFile(Uri uri) {

        databaseExecutor.execute(() -> {
            try {
                String encodedData = cryptographic.encodeFile(context, uri);
                String date = "";

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    date = LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy"));
                }

                Image image = new Image(
                        pendingIdentifier,
                        pendingFilename,
                        encodedData,
                        date
                );

                db.imageDao().insert(image);

                requireActivity().runOnUiThread(() -> {
                    loadImages();
                    Toast.makeText(context, "Image added", Toast.LENGTH_SHORT).show();
                });


            } catch (Exception e) {
                requireActivity().runOnUiThread(() -> {
                    Toast.makeText(context, "Failed to save image" , Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void deleteImage(String identifier) {
        databaseExecutor.execute(() -> {
            db.imageDao().deleteImage(identifier);
            requireActivity().runOnUiThread(() -> {
                loadImages();
                Toast.makeText(context, "Image deleted", Toast.LENGTH_SHORT).show();
            });
        });
    }

    public static String generateIdentifier() {

        String characters = "ABCDEFGHIJKLMNOPQRSTUVWXYZ" + "abcdefghijklmnopqrstuvwxyz" + "0123456789";

        int length = 7;

        SecureRandom random = new SecureRandom();
        StringBuilder identifier = new StringBuilder(length);

        for (int i = 0; i < length; i++) {
            int index = random.nextInt(characters.length());
            identifier.append(characters.charAt(index));
        }

        DateTimeFormatter formatter = null;
        String currentDateTime = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            formatter = DateTimeFormatter.ofPattern("ddMMyyyyHHmmss");
            currentDateTime = LocalDateTime.now().format(formatter);
        }

        return identifier.toString() + "-" + currentDateTime;
    }
}