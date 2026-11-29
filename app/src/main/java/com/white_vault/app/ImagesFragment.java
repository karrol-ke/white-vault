package com.white_vault.app;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;

import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.card.MaterialCardView;
import com.white_vault.app.data_base.DataBase;
import com.white_vault.app.data_base.DataBaseOperator;
import com.white_vault.app.data_base.Document;
import com.white_vault.app.data_base.Image;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ImagesFragment extends Fragment {

    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();
    Context context;
    LinearLayout image_container;
    ImageButton add_button;
    DataBase db = DataBaseOperator.getDatabase();

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_images, container, false);

        image_container = view.findViewById(R.id.image_container);
        add_button = view.findViewById(R.id.add_image);

        context = getContext();

        loadImages();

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
            Document document = db.documentDao().getValue(identifier);
            requireActivity().runOnUiThread(() -> {
                if (document != null) {
                    showDocumentDetails(document);
                }
            });
        });
    }

    private void showDocumentDetails(Document document){

        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_show_document, null);

        TextView nameView = dialogView.findViewById(R.id.nameView);
        TextView dateView = dialogView.findViewById(R.id.dateView);
        TextView descriptionView = dialogView.findViewById(R.id.descriptionView);

        nameView.setText("File Name :" + document.document_name);
        dateView.setText("Date :" + document.date);
        descriptionView.setText("Decription :" + document.description);

        TextView title = new TextView(requireContext());
        title.setText("Document Details");
        title.setTextSize(20);
        title.setPadding(50, 40, 30, 20);

        AlertDialog dialog =  new AlertDialog.Builder(context)
                .setCustomTitle(title)
                .setView(dialogView)
                .setPositiveButton("Open", (dialogInterface, which) -> {
                    Intent intent = new Intent(context, DocumentViewActivity.class);
                    intent.putExtra("id", document.identifier);
                    startActivity(intent);
                })
                .setNegativeButton("Delete", (dialogInterface, which) -> {

                    new AlertDialog.Builder(context)
                            .setTitle("Delete Document")
                            .setMessage("Are you sure you want to delete context document ?")
                            .setPositiveButton("Delete", (d, w) -> {
                                deleteDocument(document.identifier);
                            })
                            .setNegativeButton("Cancel", null).show();
                }).create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Color.parseColor("#80ef80"));
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(Color.parseColor("#ff746c"));

    }
}